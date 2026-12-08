package com.example.englishwords.model;

/** A game listed on the home page. */
public record GameInfo(String key, String name, String icon, String description) {

    public String url() {
        return "/games/" + key;
    }
}
