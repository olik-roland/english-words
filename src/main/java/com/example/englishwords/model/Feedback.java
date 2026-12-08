package com.example.englishwords.model;

/** The result shown to the learner after answering one round of a game. */
public record Feedback(boolean correct, String message) {

    public static Feedback right(String message) {
        return new Feedback(true, message);
    }

    public static Feedback wrong(String message) {
        return new Feedback(false, message);
    }
}
