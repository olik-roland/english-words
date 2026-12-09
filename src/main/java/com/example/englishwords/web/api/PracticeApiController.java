package com.example.englishwords.web.api;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import com.example.englishwords.service.WordService;
import com.example.englishwords.web.api.Dto.ChooseWords;
import com.example.englishwords.web.api.Dto.PracticeView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** The practice path: choose 10 words, see how far you are, play all five games again. */
@RestController
@RequestMapping("/api/practice")
public class PracticeApiController {

    private final WordService words;
    private final PracticeSession practice;

    public PracticeApiController(WordService words, PracticeSession practice) {
        this.words = words;
        this.practice = practice;
    }

    @GetMapping
    public PracticeView state() {
        return view();
    }

    /** Starts the path with exactly 10 chosen words (422 with a message otherwise). */
    @PostMapping
    public PracticeView choose(@RequestBody ChooseWords body) {
        Set<Integer> ids = body.ids() == null ? Set.of() : new HashSet<>(body.ids());
        List<Word> chosen = words.all().stream().filter(w -> ids.contains(w.getId())).toList();
        if (chosen.size() != PracticeSession.WORD_COUNT) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "You chose " + chosen.size() + (chosen.size() == 1 ? " word" : " words")
                            + ". Please choose exactly " + PracticeSession.WORD_COUNT + ".");
        }
        practice.start(chosen);
        return view();
    }

    /** Picks 10 random words from the database and starts the path. */
    @PostMapping("/random")
    public PracticeView random() {
        List<Word> all = new ArrayList<>(words.all());
        if (all.size() < PracticeSession.WORD_COUNT) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "You need at least " + PracticeSession.WORD_COUNT + " words in your word list to practise.");
        }
        Collections.shuffle(all, ThreadLocalRandom.current());
        practice.start(all.subList(0, PracticeSession.WORD_COUNT));
        return view();
    }

    /** Plays all five games again with the same words. */
    @PostMapping("/again")
    public PracticeView again() {
        if (!practice.isActive()) {
            throw new GameLockedException(
                    "First choose the " + PracticeSession.WORD_COUNT + " words you want to practise.", "/practice");
        }
        practice.restart();
        return view();
    }

    private PracticeView view() {
        return PracticeView.of(practice, words.count());
    }
}
