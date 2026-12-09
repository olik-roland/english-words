package com.example.englishwords.web.api;

import com.example.englishwords.model.GameInfo;
import com.example.englishwords.service.PracticeSession;

/**
 * Thrown when a game may not be played yet: no words are chosen, or an earlier game is not finished.
 * {@link ApiExceptionHandler} turns it into HTTP 409 with the message and the page to go to instead.
 */
public class GameLockedException extends RuntimeException {

    private final String goTo;

    public GameLockedException(String message, String goTo) {
        super(message);
        this.goTo = goTo;
    }

    public String getGoTo() {
        return goTo;
    }

    /** Throws when the learner may not play this game right now. */
    public static void check(PracticeSession practice, String key) {
        if (!practice.isActive()) {
            throw new GameLockedException(
                    "First choose the " + PracticeSession.WORD_COUNT + " words you want to practise.", "/practice");
        }
        if (!practice.isUnlocked(key)) {
            GameInfo current = practice.getCurrentGame();
            throw new GameLockedException(
                    "🔒 The games go in order. Finish \"" + current.name() + "\" first.", current.url());
        }
    }
}
