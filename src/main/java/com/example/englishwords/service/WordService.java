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
 * Learners can add their own words; they are kept in memory until the app restarts.
 */
@Service
public class WordService {

    public static final List<String> PARTS_OF_SPEECH = List.of(
            "noun", "verb", "adjective", "adverb", "preposition", "conjunction", "pronoun", "interjection");

    private final List<Word> words = new CopyOnWriteArrayList<>(List.of(
            new Word(1, "Achieve", "verb",
                    "To succeed in reaching a goal or result through effort.",
                    "She studied every day to achieve her dream of becoming a doctor."),
            new Word(2, "Borrow", "verb",
                    "To take something from someone with the promise to give it back.",
                    "Can I borrow your pen for a moment?"),
            new Word(3, "Brave", "adjective",
                    "Ready to face danger or pain without showing fear.",
                    "The brave firefighter ran into the burning house to save the cat."),
            new Word(4, "Curious", "adjective",
                    "Eager to know or learn something new.",
                    "The curious child asked many questions about the stars."),
            new Word(5, "Delighted", "adjective",
                    "Feeling or showing great pleasure.",
                    "Grandma was delighted to receive flowers on her birthday."),
            new Word(6, "Enormous", "adjective",
                    "Very large in size, amount or degree.",
                    "An enormous whale swam right past our small boat."),
            new Word(7, "Fragile", "adjective",
                    "Easily broken or damaged.",
                    "Be careful with that glass vase, it is very fragile."),
            new Word(8, "Generous", "adjective",
                    "Happy to give more money, time or help than is expected.",
                    "Our generous neighbour shared her homemade cake with everyone."),
            new Word(9, "Journey", "noun",
                    "An act of travelling from one place to another.",
                    "The train journey from London to Paris takes about two hours."),
            new Word(10, "Knowledge", "noun",
                    "Facts, information and skills gained through learning or experience.",
                    "Reading books is a great way to gain knowledge.")
    ));

    public List<Word> all() {
        return List.copyOf(words);
    }

    /**
     * Checks a new word before it is added.
     *
     * @return the problems found, empty when the word can be added
     */
    public List<String> validate(String term, String partOfSpeech, String meaning, String example) {
        List<String> problems = new ArrayList<>();
        String t = clean(term);
        if (t.isEmpty()) {
            problems.add("Please enter the word.");
        } else if (!t.matches("[A-Za-z]+")) {
            problems.add("The word must be one word made only of the letters A to Z (Hangman needs this).");
        } else if (words.stream().anyMatch(w -> w.matches(t))) {
            problems.add("\"" + t + "\" is already in the word list.");
        }
        if (!PARTS_OF_SPEECH.contains(clean(partOfSpeech))) {
            problems.add("Please choose a part of speech.");
        }
        if (clean(meaning).isEmpty()) {
            problems.add("Please enter the meaning.");
        }
        String e = clean(example);
        if (e.isEmpty()) {
            problems.add("Please enter an example sentence.");
        } else if (!t.isEmpty() && !new Word(0, t, "", "", e).exampleWithBlank().contains("_____")) {
            problems.add("The example sentence must contain the word \"" + t + "\" (Fill in the Blank needs this).");
        }
        return problems;
    }

    /**
     * Adds a new word to the end of the list. Call {@link #validate} first to show the learner what is wrong.
     *
     * @throws IllegalArgumentException when the word is not valid
     */
    public synchronized Word add(String term, String partOfSpeech, String meaning, String example) {
        List<String> problems = validate(term, partOfSpeech, meaning, example);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", problems));
        }
        String t = clean(term);
        int id = words.stream().mapToInt(Word::id).max().orElse(0) + 1;
        Word word = new Word(id, Character.toUpperCase(t.charAt(0)) + t.substring(1),
                clean(partOfSpeech), clean(meaning), clean(example));
        words.add(word);
        return word;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public int count() {
        return words.size();
    }

    public Optional<Word> findById(int id) {
        return words.stream().filter(w -> w.id() == id).findFirst();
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
                .filter(w -> w.id() != exclude.id())
                .limit(count)
                .toList();
    }
}
