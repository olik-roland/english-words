package com.example.englishwords.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One vocabulary card: the English word, its part of speech, its English meaning,
 * its Hungarian meaning and an example sentence that contains the word.
 */
public class Word {

    private final int id;
    private String term;
    private String partOfSpeech;
    private String meaning;
    private String hungarian;
    private String example;

    public Word(int id, String term, String partOfSpeech, String meaning, String hungarian, String example) {
        this.id = id;
        this.term = term;
        this.partOfSpeech = partOfSpeech;
        this.meaning = meaning;
        this.hungarian = hungarian;
        this.example = example;
    }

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

    public int getId() {
        return id;
    }

    public String getTerm() {
        return term;
    }

    public void setTerm(String term) {
        this.term = term;
    }

    public String getPartOfSpeech() {
        return partOfSpeech;
    }

    public void setPartOfSpeech(String partOfSpeech) {
        this.partOfSpeech = partOfSpeech;
    }

    public String getMeaning() {
        return meaning;
    }

    public void setMeaning(String meaning) {
        this.meaning = meaning;
    }

    /** The meaning in Hungarian (magyar jelentés). */
    public String getHungarian() {
        return hungarian;
    }

    public void setHungarian(String hungarian) {
        this.hungarian = hungarian;
    }

    public String getExample() {
        return example;
    }

    public void setExample(String example) {
        this.example = example;
    }

    /** Two words are the same card when they have the same id. */
    @Override
    public boolean equals(Object o) {
        return o instanceof Word other && id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return term + " (" + partOfSpeech + "): " + meaning + " / " + hungarian;
    }
}
