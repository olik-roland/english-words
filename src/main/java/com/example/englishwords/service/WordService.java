package com.example.englishwords.service;

import com.example.englishwords.model.Word;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Holds the vocabulary list and hands out shuffled copies of it to the games.
 * The words are saved in the database (see {@link WordRepository}), so added and deleted
 * words stay that way after the app restarts. The starter words live in {@link DefaultWords}.
 */
@Service
@Transactional(readOnly = true)
public class WordService {

    public static final List<String> PARTS_OF_SPEECH = List.of(
            "noun", "verb", "adjective", "adverb", "preposition", "conjunction", "pronoun", "interjection");

    private final WordRepository repository;

    public WordService(WordRepository repository) {
        this.repository = repository;
    }

    public List<Word> all() {
        return repository.findAllByOrderByIdAsc();
    }

    public int count() {
        return (int) repository.count();
    }

    public boolean isEmpty() {
        return repository.count() == 0;
    }

    public Optional<Word> findById(int id) {
        return repository.findById(id);
    }

    /**
     * Checks a new word before it is added.
     *
     * @return the problems found, empty when the word can be added
     */
    public List<String> validate(String term, String partOfSpeech, String meaning, String hungarian, String example) {
        List<String> problems = validateTerm(term);
        String t = clean(term);
        if (!PARTS_OF_SPEECH.contains(clean(partOfSpeech))) {
            problems.add("Please choose a part of speech.");
        }
        checkText(problems, meaning, "Please enter the English meaning.", "The English meaning");
        checkText(problems, hungarian, "Please enter the Hungarian meaning.", "The Hungarian meaning");
        String e = clean(example);
        if (e.isEmpty()) {
            problems.add("Please enter an example sentence.");
        } else if (e.length() > Word.MAX_TEXT) {
            problems.add("The example sentence is too long (at most " + Word.MAX_TEXT + " characters).");
        } else if (!t.isEmpty() && !new Word(t, "", "", "", e).exampleWithBlank().contains("_____")) {
            problems.add("The example sentence must contain the word \"" + t + "\" (Fill in the Blank needs this).");
        }
        return problems;
    }

    private static void checkText(List<String> problems, String value, String missing, String name) {
        String v = clean(value);
        if (v.isEmpty()) {
            problems.add(missing);
        } else if (v.length() > Word.MAX_TEXT) {
            problems.add(name + " is too long (at most " + Word.MAX_TEXT + " characters).");
        }
    }

    /** Checks only the English word itself (before asking the AI about it). */
    public List<String> validateTerm(String term) {
        List<String> problems = new ArrayList<>();
        String t = clean(term);
        if (t.isEmpty()) {
            problems.add("Please enter the word.");
        } else if (!t.matches("[A-Za-z]+")) {
            problems.add("The word must be one word made only of the letters A to Z (Hangman needs this).");
        } else if (t.length() > Word.MAX_TERM) {
            problems.add("The word is too long (at most " + Word.MAX_TERM + " letters).");
        } else if (repository.existsByTermIgnoreCase(t)) {
            problems.add("\"" + t + "\" is already in the word list.");
        }
        return problems;
    }

    /**
     * Saves a new word at the end of the list. Call {@link #validate} first to show the learner what is wrong.
     *
     * @throws IllegalArgumentException when the word is not valid
     */
    @Transactional
    public Word add(String term, String partOfSpeech, String meaning, String hungarian, String example) {
        List<String> problems = validate(term, partOfSpeech, meaning, hungarian, example);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", problems));
        }
        String t = clean(term);
        return repository.save(new Word(Character.toUpperCase(t.charAt(0)) + t.substring(1),
                clean(partOfSpeech), clean(meaning), clean(hungarian), clean(example)));
    }

    /**
     * Deletes one word.
     *
     * @return the deleted word, or empty when there was no word with that id
     */
    @Transactional
    public Optional<Word> delete(int id) {
        Optional<Word> word = repository.findById(id);
        word.ifPresent(repository::delete);
        return word;
    }

    /** Deletes every word. */
    @Transactional
    public void clear() {
        repository.deleteAllInBatch();
    }

    /** Throws away all changes and goes back to the starter words (they get new ids). */
    @Transactional
    public void restoreDefaults() {
        repository.deleteAllInBatch();
        repository.flush();
        repository.saveAll(DefaultWords.create());
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    /** The word at a position in the list; positions wrap around so paging never runs off the end. */
    public Word atPosition(int position) {
        List<Word> snapshot = all();
        return snapshot.get(Math.floorMod(position, snapshot.size()));
    }

    /** A new list with every word in random order. */
    public List<Word> shuffled() {
        List<Word> copy = new ArrayList<>(all());
        Collections.shuffle(copy, ThreadLocalRandom.current());
        return copy;
    }

    /** Up to {@code count} random words that are not {@code exclude}, used as wrong answer options. */
    public List<Word> distractors(Word exclude, int count) {
        return shuffled().stream()
                .filter(w -> w.getId() != exclude.getId())
                .limit(count)
                .toList();
    }
}
