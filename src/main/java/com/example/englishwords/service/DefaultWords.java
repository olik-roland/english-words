package com.example.englishwords.service;

import com.example.englishwords.model.Word;

import java.util.List;

/**
 * The starter words the app begins with (and goes back to with "Restore starter words").
 * To change the built-in words, edit this list.
 */
public final class DefaultWords {

    private DefaultWords() {
    }

    /** A fresh copy of the starter words, numbered from 1. */
    public static List<Word> create() {
        return List.of(
                new Word(1, "Achieve", "verb",
                        "To succeed in reaching a goal or result through effort.",
                        "elér, megvalósít",
                        "She studied every day to achieve her dream of becoming a doctor."),
                new Word(2, "Borrow", "verb",
                        "To take something from someone with the promise to give it back.",
                        "kölcsönkér, kölcsönvesz",
                        "Can I borrow your pen for a moment?"),
                new Word(3, "Brave", "adjective",
                        "Ready to face danger or pain without showing fear.",
                        "bátor",
                        "The brave firefighter ran into the burning house to save the cat."),
                new Word(4, "Curious", "adjective",
                        "Eager to know or learn something new.",
                        "kíváncsi",
                        "The curious child asked many questions about the stars."),
                new Word(5, "Delighted", "adjective",
                        "Feeling or showing great pleasure.",
                        "elragadtatott, nagyon boldog",
                        "Grandma was delighted to receive flowers on her birthday."),
                new Word(6, "Enormous", "adjective",
                        "Very large in size, amount or degree.",
                        "hatalmas, óriási",
                        "An enormous whale swam right past our small boat."),
                new Word(7, "Fragile", "adjective",
                        "Easily broken or damaged.",
                        "törékeny",
                        "Be careful with that glass vase, it is very fragile."),
                new Word(8, "Generous", "adjective",
                        "Happy to give more money, time or help than is expected.",
                        "nagylelkű, bőkezű",
                        "Our generous neighbour shared her homemade cake with everyone."),
                new Word(9, "Journey", "noun",
                        "An act of travelling from one place to another.",
                        "utazás, út",
                        "The train journey from London to Paris takes about two hours."),
                new Word(10, "Knowledge", "noun",
                        "Facts, information and skills gained through learning or experience.",
                        "tudás",
                        "Reading books is a great way to gain knowledge.")
        );
    }
}
