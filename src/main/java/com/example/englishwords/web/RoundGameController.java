package com.example.englishwords.web;

import com.example.englishwords.game.RoundBasedGame;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.PracticeSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * Runs the three one-question-per-word games: Meaning Quiz, Word Scramble and Fill in the Blank.
 * Every action is a plain form POST followed by a redirect, so no JavaScript is needed.
 */
@Controller
@RequestMapping("/games/{key}")
public class RoundGameController {

    /** Session-scoped games keyed by bean name ("quiz", "scramble", "fillblank"). */
    private final Map<String, RoundBasedGame> games;
    private final Progress progress;
    private final PracticeSession practice;

    public RoundGameController(Map<String, RoundBasedGame> games, Progress progress, PracticeSession practice) {
        this.practice = practice;
        this.games = games;
        this.progress = progress;
    }

    @GetMapping
    public String show(@PathVariable String key, Model model, RedirectAttributes redirect) {
        RoundBasedGame game = game(key);
        String locked = PracticeController.redirectIfLocked(practice, key, redirect);
        if (locked != null) {
            return locked;
        }
        game.ensureStarted();
        model.addAttribute("game", game);
        model.addAttribute("feedback", game.takeFeedback());
        model.addAttribute("best", progress.getBest().get(key));
        return "games/" + key;
    }

    @PostMapping("/answer")
    public String answer(@PathVariable String key,
                         @RequestParam(defaultValue = "") String answer,
                         @RequestParam(required = false) String skip) {
        RoundBasedGame game = game(key);
        boolean finished = game.answer(skip != null ? "" : answer);
        if (finished) {
            progress.record(key, game.getScore(), game.getTotal());
            practice.complete(key, game.getScore(), game.getTotal());
        }
        return "redirect:/games/" + key;
    }

    @PostMapping("/restart")
    public String restart(@PathVariable String key) {
        if (practice.isUnlocked(key)) {
            game(key).start();
        }
        return "redirect:/games/" + key;
    }

    private RoundBasedGame game(String key) {
        RoundBasedGame game = games.get(key);
        if (game == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No game called " + key);
        }
        return game;
    }
}
