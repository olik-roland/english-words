package com.example.englishwords.web;

import com.example.englishwords.service.PracticeSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the learner's practice path available to every page as {@code practice} (for the step bar and buttons). */
@ControllerAdvice
public class PracticeModelAdvice {

    private final PracticeSession practice;

    public PracticeModelAdvice(PracticeSession practice) {
        this.practice = practice;
    }

    @ModelAttribute("practice")
    public PracticeSession practice() {
        return practice;
    }
}
