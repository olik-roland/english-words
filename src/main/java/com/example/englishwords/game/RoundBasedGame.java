package com.example.englishwords.game;

import com.example.englishwords.model.Feedback;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;

import java.util.List;

/**
 * A game that asks one question per word, going through the learner's chosen words in random order.
 * Subclasses decide what the question looks like and how an answer is checked.
 * Each subclass is session scoped, so every learner has their own game in progress.
 */
public abstract class RoundBasedGame {

    protected final PracticeSession practice;
    private int version;

    private List<Word> rounds = List.of();
    private int index;
    private int score;
    private Feedback feedback;
    private boolean started;

    protected RoundBasedGame(PracticeSession practice) {
        this.practice = practice;
    }

    /** Key used in URLs, template names and the progress table. */
    public abstract String getKey();

    public abstract String getTitle();

    protected abstract boolean isCorrect(Word word, String answer);

    /** Called whenever a new round begins, so a game can prepare options, scrambled letters and so on. */
    protected void prepareRound(Word word) {
    }

    public void start() {
        rounds = practice.shuffled();
        version = practice.getVersion();
        index = 0;
        score = 0;
        feedback = null;
        started = true;
        if (!rounds.isEmpty()) {
            prepareRound(rounds.get(0));
        }
    }

    /** Starts the game the first time, and again whenever the learner chose new words or restarted the path. */
    public void ensureStarted() {
        if (!started || version != practice.getVersion()) {
            start();
        }
    }

    /** True when the learner chose new words since this game started (an answer from an old page is ignored). */
    private boolean isOutdated() {
        return version != practice.getVersion();
    }

    /**
     * Checks the answer for the current round and moves on to the next one.
     *
     * @return true when this answer finished the game
     */
    public boolean answer(String answer) {
        if (!started || isFinished() || isOutdated()) {
            return false;
        }
        Word word = getCurrentWord();
        boolean correct = isCorrect(word, answer);
        if (correct) {
            score++;
            feedback = Feedback.right("Correct! \"" + word.getTerm() + "\" means: " + word.getMeaning()
                    + " (magyarul: " + word.getHungarian() + ")");
        } else {
            feedback = Feedback.wrong("Not quite. The answer was \"" + word.getTerm() + "\": " + word.getMeaning()
                    + " (magyarul: " + word.getHungarian() + ")");
        }
        index++;
        if (!isFinished()) {
            prepareRound(getCurrentWord());
        }
        return isFinished();
    }

    /** Returns the feedback for the last answer once, so it is not shown again on reload. */
    public Feedback takeFeedback() {
        Feedback result = feedback;
        feedback = null;
        return result;
    }

    public Word getCurrentWord() {
        return isFinished() ? null : rounds.get(index);
    }

    public boolean isFinished() {
        return started && index >= rounds.size();
    }

    public int getRoundNumber() {
        return Math.min(index + 1, rounds.size());
    }

    public int getAnswered() {
        return index;
    }

    public int getTotal() {
        return rounds.size();
    }

    public int getScore() {
        return score;
    }
}
