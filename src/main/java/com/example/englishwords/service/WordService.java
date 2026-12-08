package com.example.englishwords.service;

import com.example.englishwords.model.Word;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/** Holds the vocabulary list and hands out shuffled copies of it to the games. */
@Service
public class WordService {

    private final List<Word> words = List.of(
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
    );

    public List<Word> all() {
        return words;
    }

    public int count() {
        return words.size();
    }

    public Optional<Word> findById(int id) {
        return words.stream().filter(w -> w.id() == id).findFirst();
    }

    /** The word at a position in the list; positions wrap around so paging never runs off the end. */
    public Word atPosition(int position) {
        return words.get(Math.floorMod(position, words.size()));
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
