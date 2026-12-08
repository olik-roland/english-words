package com.example.englishwords.model;

/** A finished game's result. */
public record Score(int points, int total) {

    public int percent() {
        return total == 0 ? 0 : Math.round(points * 100f / total);
    }

    public boolean isBetterThan(Score other) {
        return other == null || percent() > other.percent();
    }
}
