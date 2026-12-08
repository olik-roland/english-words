package com.example.englishwords.game;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Game 1: see a word, pick its meaning from four options. */
@Component(QuizGame.KEY)
@SessionScope
public class QuizGame extends RoundBasedGame {

    public static final String KEY = "quiz";
    private static final int OPTION_COUNT = 4;

    private List<Word> options = List.of();

    public QuizGame(PracticeSession practice) {
        super(practice);
    }

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public String getTitle() {
        return "Meaning Quiz";
    }

    @Override
    protected void prepareRound(Word word) {
        List<Word> list = new ArrayList<>(practice.distractors(word, OPTION_COUNT - 1));
        list.add(word);
        Collections.shuffle(list, ThreadLocalRandom.current());
        options = list;
    }

    /** The answer is the id of the word whose meaning was picked. */
    @Override
    protected boolean isCorrect(Word word, String answer) {
        return String.valueOf(word.getId()).equals(answer);
    }

    public List<Word> getOptions() {
        return options;
    }
}
