package com.example.englishwords.web;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.GameInfo;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.WordAiService;
import com.example.englishwords.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Home page, the word list and the flashcards. */
@Controller
public class HomeController {

    static final List<GameInfo> GAMES = List.of(
            new GameInfo(QuizGame.KEY, "Meaning Quiz", "❓",
                    "See a word and choose its correct meaning from four options."),
            new GameInfo(ScrambleGame.KEY, "Word Scramble", "🔀",
                    "The letters are mixed up. Use the meaning as a hint and type the word."),
            new GameInfo(MatchingGame.KEY, "Match Up", "🧩",
                    "Match every word with its meaning, then check your answers."),
            new GameInfo(HangmanGame.KEY, "Hangman", "🔤",
                    "Guess the hidden word letter by letter before you run out of lives."),
            new GameInfo(FillBlankGame.KEY, "Fill in the Blank", "✏️",
                    "Read an example sentence and type the missing word.")
    );

    private final WordService words;
    private final Progress progress;
    private final WordAiService ai;

    public HomeController(WordService words, Progress progress, WordAiService ai) {
        this.words = words;
        this.progress = progress;
        this.ai = ai;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("games", GAMES);
        model.addAttribute("progress", progress);
        model.addAttribute("wordCount", words.count());
        return "index";
    }

    @GetMapping("/learn")
    public String learn(Model model) {
        model.addAttribute("words", words.all());
        return "learn";
    }

    /**
     * The add page. Normally only the English word is asked for and the AI fills in the rest;
     * with {@code manual=true} (or when the AI is not set up) every field is shown.
     */
    @GetMapping("/learn/add")
    public String addWordForm(@RequestParam(defaultValue = "false") boolean manual, Model model) {
        return showAddForm(model, manual || !ai.isConfigured(), null,
                ai.isConfigured() ? null : "The AI is not set up yet, so please fill in every field yourself.",
                "", "", "", "", "");
    }

    /** Asks the AI about the word and saves the card; if anything goes wrong, shows the full form to finish by hand. */
    @PostMapping("/learn/add/ai")
    public String addWordWithAi(@RequestParam(defaultValue = "") String term, Model model,
                                RedirectAttributes redirect) {
        String t = term.trim();
        List<String> termProblems = words.validateTerm(t);
        if (!termProblems.isEmpty()) {
            return showAddForm(model, false, termProblems, null, t, "", "", "", "");
        }
        WordAiService.Suggestion s;
        try {
            s = ai.suggest(t);
        } catch (WordAiService.AiException e) {
            return showAddForm(model, true, null, e.getMessage(), t, "", "", "", "");
        }
        if (!s.isEnglishWord()) {
            String hint = s.term() != null && !s.term().isBlank() && !s.term().equalsIgnoreCase(t)
                    ? " Did you mean \"" + s.term() + "\"?" : "";
            return showAddForm(model, false,
                    List.of("\"" + t + "\" does not look like an English word. Check the spelling." + hint),
                    null, t, "", "", "", "");
        }
        List<String> problems = words.validate(t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example());
        if (!problems.isEmpty()) {
            return showAddForm(model, true, problems,
                    "The AI filled in the card, but something needs fixing. Correct it and press Add card.",
                    t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example());
        }
        Word added = words.add(t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example());
        redirect.addFlashAttribute("message", "✨ \"" + added.getTerm() + "\" was added with AI: "
                + added.getMeaning() + " (" + added.getHungarian() + ")");
        return "redirect:/learn";
    }

    /** Adds a word typed in by hand, or shows the form again with the problems and what the learner typed. */
    @PostMapping("/learn/add")
    public String addWord(@RequestParam(defaultValue = "") String term,
                          @RequestParam(defaultValue = "") String partOfSpeech,
                          @RequestParam(defaultValue = "") String meaning,
                          @RequestParam(defaultValue = "") String hungarian,
                          @RequestParam(defaultValue = "") String example,
                          Model model, RedirectAttributes redirect) {
        List<String> problems = words.validate(term, partOfSpeech, meaning, hungarian, example);
        if (!problems.isEmpty()) {
            return showAddForm(model, true, problems, null, term, partOfSpeech, meaning, hungarian, example);
        }
        Word added = words.add(term, partOfSpeech, meaning, hungarian, example);
        redirect.addFlashAttribute("message", "\"" + added.getTerm() + "\" was added to your cards.");
        return "redirect:/learn";
    }

    private String showAddForm(Model model, boolean manual, List<String> problems, String note,
                               String term, String partOfSpeech, String meaning, String hungarian, String example) {
        model.addAttribute("manual", manual);
        model.addAttribute("aiReady", ai.isConfigured());
        model.addAttribute("partsOfSpeech", WordService.PARTS_OF_SPEECH);
        model.addAttribute("problems", problems);
        model.addAttribute("note", note);
        model.addAttribute("term", term);
        model.addAttribute("partOfSpeech", partOfSpeech);
        model.addAttribute("meaning", meaning);
        model.addAttribute("hungarian", hungarian);
        model.addAttribute("example", example);
        return "add-word";
    }

    @PostMapping("/learn/delete/{id}")
    public String deleteWord(@PathVariable int id, RedirectAttributes redirect) {
        words.delete(id).ifPresent(w ->
                redirect.addFlashAttribute("message", "\"" + w.getTerm() + "\" was deleted."));
        return "redirect:/learn";
    }

    @PostMapping("/learn/clear")
    public String clearWords(RedirectAttributes redirect) {
        words.clear();
        redirect.addFlashAttribute("message", "All words were deleted.");
        return "redirect:/learn";
    }

    @PostMapping("/learn/restore")
    public String restoreWords(RedirectAttributes redirect) {
        words.restoreDefaults();
        redirect.addFlashAttribute("message", "The starter words are back.");
        return "redirect:/learn";
    }

    @GetMapping("/learn/flashcards")
    public String flashcards(@RequestParam(defaultValue = "0") int card, Model model) {
        if (words.isEmpty()) {
            return "no-words";
        }
        int position = Math.floorMod(card, words.count());
        model.addAttribute("word", words.atPosition(position));
        model.addAttribute("position", position);
        model.addAttribute("total", words.count());
        model.addAttribute("previous", Math.floorMod(position - 1, words.count()));
        model.addAttribute("next", Math.floorMod(position + 1, words.count()));
        return "flashcards";
    }
}
