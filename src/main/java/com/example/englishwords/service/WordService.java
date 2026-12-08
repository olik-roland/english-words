package com.example.englishwords.service;

import com.example.englishwords.model.Word;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Holds the vocabulary list and hands out shuffled copies of it to the games.
 * Learners can add and delete words; changes are kept in memory until the app restarts.
 * The starter words live in {@link DefaultWords}.
 */
@Service
public class WordService {

    public static final List<String> PARTS_OF_SPEECH = List.of(
            "noun", "verb", "adjective", "adverb", "preposition", "conjunction", "pronoun", "interjection");

    private final List<Word> words = new CopyOnWriteArrayList<>(DefaultWords.create());

    /** Ids are never reused, so an old form or game can't point at a different word after a delete. */
    private int nextId = words.stream().mapToInt(Word::getId).max().orElse(0) + 1;

    public List<Word> all() {
        return List.copyOf(words);
    }

    public int count() {
        return words.size();
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    public Optional<Word> findById(int id) {
        return words.stream().filter(w -> w.getId() == id).findFirst();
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
        if (clean(meaning).isEmpty()) {
            problems.add("Please enter the English meaning.");
        }
        if (clean(hungarian).isEmpty()) {
            problems.add("Please enter the Hungarian meaning.");
        }
        String e = clean(example);
        if (e.isEmpty()) {
            problems.add("Please enter an example sentence.");
        } else if (!t.isEmpty() && !new Word(0, t, "", "", "", e).exampleWithBlank().contains("_____")) {
            problems.add("The example sentence must contain the word \"" + t + "\" (Fill in the Blank needs this).");
        }
        return problems;
    }

    /** Checks only the English word itself (before asking the AI about it). */
    public List<String> validateTerm(String term) {
        List<String> problems = new ArrayList<>();
        String t = clean(term);
        if (t.isEmpty()) {
            problems.add("Please enter the word.");
        } else if (!t.matches("[A-Za-z]+")) {
            problems.add("The word must be one word made only of the letters A to Z (Hangman needs this).");
        } else if (words.stream().anyMatch(w -> w.matches(t))) {
            problems.add("\"" + t + "\" is already in the word list.");
        }
        return problems;
    }

    /**
     * Adds a new word to the end of the list. Call {@link #validate} first to show the learner what is wrong.
     *
     * @throws IllegalArgumentException when the word is not valid
     */
    public synchronized Word add(String term, String partOfSpeech, String meaning, String hungarian, String example) {
        List<String> problems = validate(term, partOfSpeech, meaning, hungarian, example);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", problems));
        }
        String t = clean(term);
        Word word = new Word(nextId++, Character.toUpperCase(t.charAt(0)) + t.substring(1),
                clean(partOfSpeech), clean(meaning), clean(hungarian), clean(example));
        words.add(word);
        return word;
    }

    /**
     * Deletes one word.
     *
     * @return the deleted word, or empty when there was no word with that id
     */
    public synchronized Optional<Word> delete(int id) {
        Optional<Word> word = findById(id);
        word.ifPresent(words::remove);
        return word;
    }

    /** Deletes every word. */
    public synchronized void clear() {
        words.clear();
    }

    /** Throws away all changes and goes back to the starter words. */
    public synchronized void restoreDefaults() {
        words.clear();
        words.addAll(DefaultWords.create());
        nextId = Math.max(nextId, words.stream().mapToInt(Word::getId).max().orElse(0) + 1);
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
        List<Word> copy = new ArrayList<>(words);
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
