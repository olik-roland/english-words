package com.example.englishwords.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One vocabulary card: the English word, its part of speech, its English meaning,
 * its Hungarian meaning and an example sentence that contains the word.
 * Each card is one row of the {@code words} table in the database.
 */
@Entity
@Table(name = "words")
public class Word {

    /** Field lengths, the same as the columns in the database. */
    public static final int MAX_TERM = 50;
    public static final int MAX_TEXT = 500;

    /** Given by the database when the word is saved; never reused after a delete. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = MAX_TERM)
    private String term;

    @Column(name = "part_of_speech", nullable = false, length = 20)
    private String partOfSpeech;

    @Column(nullable = false, length = MAX_TEXT)
    private String meaning;

    @Column(nullable = false, length = MAX_TEXT)
    private String hungarian;

    @Column(nullable = false, length = MAX_TEXT)
    private String example;

    /** Needed by JPA. */
    protected Word() {
    }

    /** A new word that is not saved yet (the database gives it an id). */
    public Word(String term, String partOfSpeech, String meaning, String hungarian, String example) {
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

    /** The id, or 0 for a word that is not saved yet. */
    public int getId() {
        return id == null ? 0 : id;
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

    /** Two saved words are the same card when they have the same id. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof Word other && id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return term + " (" + partOfSpeech + "): " + meaning + " / " + hungarian;
    }
}
