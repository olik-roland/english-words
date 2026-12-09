package com.example.englishwords.service;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.GameInfo;
import com.example.englishwords.model.Score;
import com.example.englishwords.model.Word;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One learner's practice: the 10 words they chose from the database and how far they are
 * on the path through the five games. The games must be played in order; finishing one unlocks the next.
 * Session scoped, so every learner has their own.
 */
@Component
@SessionScope
public class PracticeSession {

    /** How many words the learner picks before playing. */
    public static final int WORD_COUNT = 10;

    /** The five games, in the order they must be played. */
    public static final List<GameInfo> GAMES = List.of(
            new GameInfo(QuizGame.KEY, "Meaning Quiz", "❓",
                    "See a word and choose its correct meaning from four options."),
            new GameInfo(ScrambleGame.KEY, "Word Scramble", "🔀",
                    "The letters are mixed up. Use the Hungarian meaning as a hint and type the English word."),
            new GameInfo(MatchingGame.KEY, "Match Up", "🧩",
                    "Match every English word with its Hungarian meaning, then check your answers."),
            new GameInfo(HangmanGame.KEY, "Hangman", "🔤",
                    "Guess the hidden word letter by letter before you run out of lives."),
            new GameInfo(FillBlankGame.KEY, "Fill in the Blank", "✏️",
                    "Read an example sentence and type the missing word.")
    );

    public enum Status { DONE, CURRENT, LOCKED }

    /** One game on the path, as shown on the home page and the step bar. */
    public record Step(int number, GameInfo game, Status status, Score score) {
    }

    private List<Word> words = List.of();
    private int step;
    private final Map<String, Score> results = new HashMap<>();
    /** Goes up every time a new path starts, so the games know to start over with the new words. */
    private int version;

    /** Starts a new path with these words. */
    public void start(List<Word> chosen) {
        words = List.copyOf(chosen);
        restart();
    }

    /** Plays all five games again with the same words. */
    public void restart() {
        step = 0;
        results.clear();
        version++;
    }

    /** True once the learner has chosen their words. */
    public boolean isActive() {
        return !words.isEmpty();
    }

    public List<Word> getWords() {
        return words;
    }

    public List<Integer> getWordIds() {
        return words.stream().map(Word::getId).toList();
    }

    public Optional<Word> findById(int id) {
        return words.stream().filter(w -> w.getId() == id).findFirst();
    }

    /** A new list with the chosen words in random order. */
    public List<Word> shuffled() {
        List<Word> copy = new ArrayList<>(words);
        Collections.shuffle(copy, ThreadLocalRandom.current());
        return copy;
    }

    /** Up to {@code count} random chosen words that are not {@code exclude}, used as wrong answer options. */
    public List<Word> distractors(Word exclude, int count) {
        return shuffled().stream().filter(w -> w.getId() != exclude.getId()).limit(count).toList();
    }

    public int getVersion() {
        return version;
    }

    /** A game can be played once every game before it is finished. */
    public boolean isUnlocked(String key) {
        int index = indexOf(key);
        return isActive() && index >= 0 && index <= step;
    }

    /**
     * Called when a game is finished. If it was the game the learner is up to, its score is kept
     * and the next game unlocks. Playing an earlier game again does not change the path.
     */
    public void complete(String key, int points, int total) {
        if (isActive() && indexOf(key) == step) {
            results.put(key, new Score(points, total));
            step++;
        }
    }

    /** The game the learner has to play next, or null when all five are done. */
    public GameInfo getCurrentGame() {
        return step < GAMES.size() ? GAMES.get(step) : null;
    }

    /** True when all five games are done. */
    public boolean isFinished() {
        return isActive() && step >= GAMES.size();
    }

    public int getGamesDone() {
        return Math.min(step, GAMES.size());
    }

    /** The position of a game on the path, counted from 1. */
    public int numberOf(String key) {
        return indexOf(key) + 1;
    }

    public List<Step> getSteps() {
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < GAMES.size(); i++) {
            GameInfo g = GAMES.get(i);
            Status status = !isActive() || i > step ? Status.LOCKED : i < step ? Status.DONE : Status.CURRENT;
            steps.add(new Step(i + 1, g, status, results.get(g.key())));
        }
        return steps;
    }

    public int getTotalPoints() {
        return results.values().stream().mapToInt(Score::points).sum();
    }

    public int getTotalPossible() {
        return results.values().stream().mapToInt(Score::total).sum();
    }

    public Score getTotal() {
        return new Score(getTotalPoints(), getTotalPossible());
    }

    private static int indexOf(String key) {
        for (int i = 0; i < GAMES.size(); i++) {
            if (GAMES.get(i).key().equals(key)) {
                return i;
            }
        }
        return -1;
    }
}
