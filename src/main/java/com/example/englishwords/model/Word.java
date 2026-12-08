package com.example.englishwords.model;

import java.util.regex.Pattern;

/**
 * One vocabulary entry: the English word, its part of speech, its meaning
 * and an example sentence that contains the word.
 */
public record Word(int id, String term, String partOfSpeech, String meaning, String example) {

    /** True when the learner's answer is this word (case and surrounding spaces are ignored). */
    public boolean matches(String answer) {
        return answer != null && term.equalsIgnoreCase(answer.trim());
    }

    /** The example sentence with this word replaced by a blank, for the fill-in-the-blank game. */
    public String exampleWithBlank() {
        return Pattern.compile("\\b" + Pattern.quote(term) + "\\b", Pattern.CASE_INSENSITIVE)
                .matcher(example)
                .replaceAll("_____");
    }
}
