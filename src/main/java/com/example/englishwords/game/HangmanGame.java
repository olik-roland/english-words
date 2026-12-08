package com.example.englishwords.game;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Game 4: guess the word one letter at a time before making six mistakes. */
@Component
@SessionScope
public class HangmanGame {

    public static final String KEY = "hangman";
    public static final int MAX_MISTAKES = 6;

    private static final String[] DRAWINGS = {
            """
              +---+
              |   |
                  |
                  |
                  |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
                  |
                  |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
              |   |
                  |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
             /|   |
                  |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
             /|\\  |
                  |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
             /|\\  |
             /    |
                  |
            =========""",
            """
              +---+
              |   |
              O   |
             /|\\  |
             / \\  |
                  |
            ========="""
    };

    /** One key of the on-screen keyboard. */
    public record Key(String letter, boolean used, boolean hit) {
    }

    private final PracticeSession practice;
    private int version;

    private List<Word> queue = List.of();
    private int index;
    private int wins;
    private final Set<Character> guessed = new LinkedHashSet<>();
    private boolean started;

    public HangmanGame(PracticeSession practice) {
        this.practice = practice;
    }

    public void start() {
        queue = practice.shuffled();
        version = practice.getVersion();
        index = 0;
        wins = 0;
        guessed.clear();
        started = true;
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

    public void guess(String input) {
        if (!started || isOutdated() || isFinished() || isRoundOver() || input == null || input.isBlank()) {
            return;
        }
        char letter = Character.toUpperCase(input.trim().charAt(0));
        if (letter < 'A' || letter > 'Z') {
            return;
        }
        guessed.add(letter);
        if (isWon()) {
            wins++;
        }
    }

    /**
     * Moves to the next word once the current one is won or lost.
     *
     * @return true when that was the last word
     */
    public boolean nextWord() {
        if (!started || isOutdated() || isFinished() || !isRoundOver()) {
            return false;
        }
        index++;
        guessed.clear();
        return isFinished();
    }

    private String target() {
        return queue.get(index).getTerm().toUpperCase();
    }

    public Word getCurrentWord() {
        return isFinished() ? null : queue.get(index);
    }

    public int getMistakes() {
        if (isFinished()) {
            return 0;
        }
        String target = target();
        return (int) guessed.stream().filter(c -> target.indexOf(c) < 0).count();
    }

    public int getLivesLeft() {
        return MAX_MISTAKES - getMistakes();
    }

    public boolean isWon() {
        if (isFinished()) {
            return false;
        }
        return target().chars().allMatch(c -> guessed.contains((char) c));
    }

    public boolean isLost() {
        return getMistakes() >= MAX_MISTAKES;
    }

    public boolean isRoundOver() {
        return isWon() || isLost();
    }

    public boolean isFinished() {
        return started && index >= queue.size();
    }

    /** The word with unguessed letters hidden as "_" (the whole word is revealed once the round is lost). */
    public List<String> getMaskedLetters() {
        List<String> result = new ArrayList<>();
        if (isFinished()) {
            return result;
        }
        boolean reveal = isLost();
        for (char c : target().toCharArray()) {
            result.add(reveal || guessed.contains(c) ? String.valueOf(c) : "_");
        }
        return result;
    }

    public List<Key> getKeyboard() {
        List<Key> keys = new ArrayList<>();
        String target = isFinished() ? "" : target();
        for (char c = 'A'; c <= 'Z'; c++) {
            boolean used = guessed.contains(c);
            keys.add(new Key(String.valueOf(c), used, used && target.indexOf(c) >= 0));
        }
        return keys;
    }

    public String getDrawing() {
        return DRAWINGS[Math.min(getMistakes(), MAX_MISTAKES)];
    }

    public int getRoundNumber() {
        return Math.min(index + 1, queue.size());
    }

    public int getAnswered() {
        return index;
    }

    public int getTotal() {
        return queue.size();
    }

    public int getWins() {
        return wins;
    }
}
