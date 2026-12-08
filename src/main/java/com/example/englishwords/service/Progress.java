package com.example.englishwords.service;

import com.example.englishwords.model.Score;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.HashMap;
import java.util.Map;

/** The learner's best score in each game, kept for the length of their browser session. */
@Component
@SessionScope
public class Progress {

    private final Map<String, Score> best = new HashMap<>();
    private final Map<String, Score> last = new HashMap<>();

    public void record(String gameKey, int points, int total) {
        Score score = new Score(points, total);
        last.put(gameKey, score);
        if (score.isBetterThan(best.get(gameKey))) {
            best.put(gameKey, score);
        }
    }

    public Map<String, Score> getBest() {
        return best;
    }

    public Score lastScore(String gameKey) {
        return last.get(gameKey);
    }

    public int getGamesCompleted() {
        return best.size();
    }
}
