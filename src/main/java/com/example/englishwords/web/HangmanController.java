package com.example.englishwords.web;

import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Hangman: each letter on the keyboard is a submit button that posts the guess to the server. */
@Controller
@RequestMapping("/games/" + HangmanGame.KEY)
public class HangmanController {

    private final HangmanGame game;
    private final Progress progress;
    private final WordService words;

    public HangmanController(HangmanGame game, Progress progress, WordService words) {
        this.words = words;
        this.game = game;
        this.progress = progress;
    }

    @GetMapping
    public String show(Model model) {
        if (words.isEmpty()) {
            return "no-words";
        }
        game.ensureStarted();
        model.addAttribute("game", game);
        model.addAttribute("best", progress.getBest().get(HangmanGame.KEY));
        return "games/hangman";
    }

    @PostMapping("/guess")
    public String guess(@RequestParam String letter) {
        game.guess(letter);
        return "redirect:/games/hangman";
    }

    @PostMapping("/next")
    public String next() {
        if (game.nextWord()) {
            progress.record(HangmanGame.KEY, game.getWins(), game.getTotal());
        }
        return "redirect:/games/hangman";
    }

    @PostMapping("/restart")
    public String restart() {
        game.start();
        return "redirect:/games/hangman";
    }
}
