package com.example.englishwords.game;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Game 2: put the mixed-up letters back in order, with the meaning as a hint. */
@Component(ScrambleGame.KEY)
@SessionScope
public class ScrambleGame extends RoundBasedGame {

    public static final String KEY = "scramble";

    private List<String> letters = List.of();

    public ScrambleGame(PracticeSession practice) {
        super(practice);
    }

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public String getTitle() {
        return "Word Scramble";
    }

    @Override
    protected void prepareRound(Word word) {
        letters = scramble(word.getTerm());
    }

    @Override
    protected boolean isCorrect(Word word, String answer) {
        return word.matches(answer);
    }

    /** Shuffles the letters of a word, making sure the result is not the word itself. */
    static List<String> scramble(String term) {
        String upper = term.toUpperCase();
        List<String> result = new ArrayList<>();
        for (char c : upper.toCharArray()) {
            result.add(String.valueOf(c));
        }
        if (result.stream().distinct().count() < 2) {
            return result;
        }
        do {
            Collections.shuffle(result, ThreadLocalRandom.current());
        } while (String.join("", result).equals(upper));
        return result;
    }

    public List<String> getLetters() {
        return letters;
    }
}
