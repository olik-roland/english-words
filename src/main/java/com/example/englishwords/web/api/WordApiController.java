package com.example.englishwords.web.api;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.WordAiService;
import com.example.englishwords.service.WordService;
import com.example.englishwords.web.api.Dto.AddResult;
import com.example.englishwords.web.api.Dto.AddWordOptions;
import com.example.englishwords.web.api.Dto.Message;
import com.example.englishwords.web.api.Dto.TermForm;
import com.example.englishwords.web.api.Dto.WordForm;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * The word list: read, add (by hand or with the AI), delete, clear and restore.
 * Adding answers 201 with the new word, or 422 with what needs fixing.
 */
@RestController
@RequestMapping("/api/words")
public class WordApiController {

    private final WordService words;
    private final WordAiService ai;

    public WordApiController(WordService words, WordAiService ai) {
        this.words = words;
        this.ai = ai;
    }

    @GetMapping
    public List<Word> all() {
        return words.all();
    }

    /** What the add form needs: the parts of speech and whether the AI is set up. */
    @GetMapping("/options")
    public AddWordOptions options() {
        return new AddWordOptions(WordService.PARTS_OF_SPEECH, ai.isConfigured());
    }

    /** Adds a word typed in by hand. */
    @PostMapping
    public ResponseEntity<AddResult> add(@RequestBody WordForm f) {
        List<String> problems = words.validate(f.term(), f.partOfSpeech(), f.meaning(), f.hungarian(), f.example());
        if (!problems.isEmpty()) {
            return fix(AddResult.fix(true, problems, null, f));
        }
        Word added = words.add(f.term(), f.partOfSpeech(), f.meaning(), f.hungarian(), f.example());
        return created(AddResult.added(added, "\"" + added.getTerm() + "\" was added to your cards."));
    }

    /** Asks the AI about the word and saves the card; if anything goes wrong, asks for the full form instead. */
    @PostMapping("/ai")
    public ResponseEntity<AddResult> addWithAi(@RequestBody TermForm form) {
        String t = form.term() == null ? "" : form.term().trim();
        List<String> termProblems = words.validateTerm(t);
        if (!termProblems.isEmpty()) {
            return fix(AddResult.fix(false, termProblems, null, WordForm.termOnly(t)));
        }
        WordAiService.Suggestion s;
        try {
            s = ai.suggest(t);
        } catch (WordAiService.AiException e) {
            return fix(AddResult.fix(true, null, e.getMessage(), WordForm.termOnly(t)));
        }
        if (!s.isEnglishWord()) {
            String hint = s.term() != null && !s.term().isBlank() && !s.term().equalsIgnoreCase(t)
                    ? " Did you mean \"" + s.term() + "\"?" : "";
            return fix(AddResult.fix(false,
                    List.of("\"" + t + "\" does not look like an English word. Check the spelling." + hint),
                    null, WordForm.termOnly(t)));
        }
        List<String> problems = words.validate(t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example());
        if (!problems.isEmpty()) {
            return fix(AddResult.fix(true, problems,
                    "The AI filled in the card, but something needs fixing. Correct it and press Add card.",
                    new WordForm(t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example())));
        }
        Word added = words.add(t, s.partOfSpeech(), s.meaning(), s.hungarian(), s.example());
        return created(AddResult.added(added, "✨ \"" + added.getTerm() + "\" was added with AI: "
                + added.getMeaning() + " (" + added.getHungarian() + ")"));
    }

    @DeleteMapping("/{id}")
    public Message delete(@PathVariable int id) {
        return words.delete(id)
                .map(w -> Message.of("\"" + w.getTerm() + "\" was deleted."))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "That word does not exist any more."));
    }

    @DeleteMapping
    public Message clear() {
        words.clear();
        return Message.of("All words were deleted.");
    }

    @PostMapping("/restore")
    public Message restore() {
        words.restoreDefaults();
        return Message.of("The starter words are back.");
    }

    private static ResponseEntity<AddResult> created(AddResult result) {
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    private static ResponseEntity<AddResult> fix(AddResult result) {
        return ResponseEntity.unprocessableEntity().body(result);
    }
}
