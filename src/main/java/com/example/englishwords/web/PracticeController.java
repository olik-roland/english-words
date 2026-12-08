package com.example.englishwords.web;

import com.example.englishwords.model.GameInfo;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import com.example.englishwords.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The practice path: the learner picks 10 words from the database, then plays the five games in order,
 * and finally sees the results of all five.
 */
@Controller
@RequestMapping("/practice")
public class PracticeController {

    private final WordService words;
    private final PracticeSession practice;

    public PracticeController(WordService words, PracticeSession practice) {
        this.words = words;
        this.practice = practice;
    }

    /**
     * Used by every game before showing it. Sends the learner to the word picker when no words are chosen yet,
     * or to the game they are up to when they try to skip ahead.
     *
     * @return a redirect, or null when the game may be played
     */
    static String redirectIfLocked(PracticeSession practice, String key, RedirectAttributes redirect) {
        if (!practice.isActive()) {
            redirect.addFlashAttribute("message",
                    "First choose the " + PracticeSession.WORD_COUNT + " words you want to practise.");
            return "redirect:/practice";
        }
        if (!practice.isUnlocked(key)) {
            GameInfo current = practice.getCurrentGame();
            redirect.addFlashAttribute("message",
                    "🔒 The games go in order. Finish \"" + current.name() + "\" first.");
            return "redirect:" + current.url();
        }
        return null;
    }

    /** The word picker. The words chosen last time are ticked already. */
    @GetMapping
    public String choose(Model model) {
        return showPicker(model, new HashSet<>(practice.getWordIds()), null);
    }

    @PostMapping
    public String start(@RequestParam(name = "ids", required = false) List<Integer> ids, Model model) {
        Set<Integer> chosenIds = ids == null ? Set.of() : new HashSet<>(ids);
        List<Word> chosen = words.all().stream().filter(w -> chosenIds.contains(w.getId())).toList();
        if (chosen.size() != PracticeSession.WORD_COUNT) {
            String problem = "You chose " + chosen.size() + (chosen.size() == 1 ? " word" : " words")
                    + ". Please choose exactly " + PracticeSession.WORD_COUNT + ".";
            return showPicker(model, chosenIds, problem);
        }
        return begin(chosen);
    }

    /** Picks 10 random words from the database and starts straight away. */
    @PostMapping("/random")
    public String random(Model model) {
        List<Word> all = new ArrayList<>(words.all());
        if (all.size() < PracticeSession.WORD_COUNT) {
            return showPicker(model, Set.of(), null);
        }
        Collections.shuffle(all, ThreadLocalRandom.current());
        return begin(all.subList(0, PracticeSession.WORD_COUNT));
    }

    /** Plays all five games again with the same words. */
    @PostMapping("/again")
    public String again() {
        if (!practice.isActive()) {
            return "redirect:/practice";
        }
        practice.restart();
        return "redirect:" + practice.getCurrentGame().url();
    }

    /** The scores of all five games, shown once the path is finished. */
    @GetMapping("/results")
    public String results(RedirectAttributes redirect) {
        if (!practice.isFinished()) {
            redirect.addFlashAttribute("message", "Finish all five games to see your results.");
            return practice.isActive() ? "redirect:" + practice.getCurrentGame().url() : "redirect:/practice";
        }
        return "practice-results";
    }

    private String begin(List<Word> chosen) {
        practice.start(chosen);
        return "redirect:" + practice.getCurrentGame().url();
    }

    private String showPicker(Model model, Collection<Integer> selected, String problem) {
        List<Word> all = words.all();
        model.addAttribute("words", all);
        model.addAttribute("selected", selected);
        model.addAttribute("needed", PracticeSession.WORD_COUNT);
        model.addAttribute("enough", all.size() >= PracticeSession.WORD_COUNT);
        model.addAttribute("problem", problem);
        return "practice";
    }
}
