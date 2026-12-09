package com.example.englishwords.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The Vue app is one page (index.html); Vue Router shows the right screen for each address.
 * When the browser asks for one of these addresses directly (a bookmark, or pressing F5),
 * the server answers with that same index.html.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/learn", "/learn/add", "/learn/flashcards", "/practice", "/practice/results", "/games/{key}"})
    public String index() {
        return "forward:/index.html";
    }
}
