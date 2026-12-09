package com.example.englishwords.model;

/**
 * The result shown to the learner after answering one round of a game:
 * whether the answer was right, and the word with its English and Hungarian meaning.
 */
public record Feedback(boolean correct, String term, String meaning, String hungarian) {

    public static Feedback of(boolean correct, Word word) {
        return new Feedback(correct, word.getTerm(), word.getMeaning(), word.getHungarian());
    }
}
