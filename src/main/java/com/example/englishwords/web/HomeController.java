package com.example.englishwords.web;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.GameInfo;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
                    "Match all ten words with their meanings, then check your answers."),
            new GameInfo(HangmanGame.KEY, "Hangman", "🔤",
                    "Guess the hidden word letter by letter before you run out of lives."),
            new GameInfo(FillBlankGame.KEY, "Fill in the Blank", "✏️",
                    "Read an example sentence and type the missing word.")
    );

    private final WordService words;
    private final Progress progress;

    public HomeController(WordService words, Progress progress) {
        this.words = words;
        this.progress = progress;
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

    @GetMapping("/learn/flashcards")
    public String flashcards(@RequestParam(defaultValue = "0") int card, Model model) {
        int position = Math.floorMod(card, words.count());
        model.addAttribute("word", words.atPosition(position));
        model.addAttribute("position", position);
        model.addAttribute("total", words.count());
        model.addAttribute("previous", Math.floorMod(position - 1, words.count()));
        model.addAttribute("next", Math.floorMod(position + 1, words.count()));
        return "flashcards";
    }
}
