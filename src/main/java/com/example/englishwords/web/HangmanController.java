package com.example.englishwords.web;

import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Hangman: each letter on the keyboard is a submit button that posts the guess to the server. */
@Controller
@RequestMapping("/games/" + HangmanGame.KEY)
public class HangmanController {

    private final HangmanGame game;
    private final Progress progress;
    private final PracticeSession practice;

    public HangmanController(HangmanGame game, Progress progress, PracticeSession practice) {
        this.practice = practice;
        this.game = game;
        this.progress = progress;
    }

    @GetMapping
    public String show(Model model, RedirectAttributes redirect) {
        String locked = PracticeController.redirectIfLocked(practice, HangmanGame.KEY, redirect);
        if (locked != null) {
            return locked;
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
            practice.complete(HangmanGame.KEY, game.getWins(), game.getTotal());
        }
        return "redirect:/games/hangman";
    }

    @PostMapping("/restart")
    public String restart() {
        if (practice.isUnlocked(HangmanGame.KEY)) {
            game.start();
        }
        return "redirect:/games/hangman";
    }
}
