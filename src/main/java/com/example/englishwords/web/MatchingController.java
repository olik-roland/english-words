package com.example.englishwords.web;

import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/** Match Up: one form with a drop-down per word; the server marks every pair. */
@Controller
@RequestMapping("/games/" + MatchingGame.KEY)
public class MatchingController {

    private final MatchingGame game;
    private final Progress progress;
    private final PracticeSession practice;

    public MatchingController(MatchingGame game, Progress progress, PracticeSession practice) {
        this.practice = practice;
        this.game = game;
        this.progress = progress;
    }

    @GetMapping
    public String show(Model model, RedirectAttributes redirect) {
        String locked = PracticeController.redirectIfLocked(practice, MatchingGame.KEY, redirect);
        if (locked != null) {
            return locked;
        }
        model.addAttribute("words", game.getWords());
        model.addAttribute("meanings", game.getMeanings());
        model.addAttribute("best", progress.getBest().get(MatchingGame.KEY));
        return "games/matching";
    }

    @PostMapping
    public String check(@RequestParam Map<String, String> choices, Model model, RedirectAttributes redirect) {
        String locked = PracticeController.redirectIfLocked(practice, MatchingGame.KEY, redirect);
        if (locked != null) {
            return locked;
        }
        MatchingGame.Result result = game.check(choices);
        progress.record(MatchingGame.KEY, result.score(), result.total());
        practice.complete(MatchingGame.KEY, result.score(), result.total());
        model.addAttribute("result", result);
        model.addAttribute("best", progress.getBest().get(MatchingGame.KEY));
        return "games/matching-result";
    }
}
