package com.example.englishwords.web;

import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/** Match Up: one form with a drop-down per word; the server marks every pair. */
@Controller
@RequestMapping("/games/" + MatchingGame.KEY)
public class MatchingController {

    private final MatchingGame game;
    private final Progress progress;
    private final WordService words;

    public MatchingController(MatchingGame game, Progress progress, WordService words) {
        this.words = words;
        this.game = game;
        this.progress = progress;
    }

    @GetMapping
    public String show(Model model) {
        if (words.isEmpty()) {
            return "no-words";
        }
        model.addAttribute("words", game.getWords());
        model.addAttribute("meanings", game.getMeanings());
        model.addAttribute("best", progress.getBest().get(MatchingGame.KEY));
        return "games/matching";
    }

    @PostMapping
    public String check(@RequestParam Map<String, String> choices, Model model) {
        MatchingGame.Result result = game.check(choices);
        progress.record(MatchingGame.KEY, result.score(), result.total());
        model.addAttribute("result", result);
        model.addAttribute("best", progress.getBest().get(MatchingGame.KEY));
        return "games/matching-result";
    }
}
