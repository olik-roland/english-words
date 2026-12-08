package com.example.englishwords.game;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Game 3: match the chosen words to their meanings at once using drop-down lists.
 * It keeps no state: the form posts every pair and this service marks them.
 */
@Service
public class MatchingGame {

    public static final String KEY = "matching";

    /** One marked row: the word, the meaning the learner picked (may be null) and whether it was right. */
    public record Row(Word word, Word chosen, boolean correct) {
    }

    public record Result(List<Row> rows, int score, int total) {
    }

    private final PracticeSession practice;

    public MatchingGame(PracticeSession practice) {
        this.practice = practice;
    }

    /** The words in random order, each shown with a drop-down. */
    public List<Word> getWords() {
        return practice.shuffled();
    }

    /** The meanings in a different random order, used as the options of every drop-down. */
    public List<Word> getMeanings() {
        return practice.shuffled();
    }

    /**
     * Marks the learner's choices.
     *
     * @param choices request parameters; "m{wordId}" holds the id of the word whose meaning was picked
     */
    public Result check(Map<String, String> choices) {
        List<Row> rows = practice.getWords().stream().map(word -> {
            Word chosen = parseId(choices.get("m" + word.getId()))
                    .flatMap(practice::findById)
                    .orElse(null);
            return new Row(word, chosen, chosen != null && chosen.getId() == word.getId());
        }).toList();
        int score = (int) rows.stream().filter(Row::correct).count();
        return new Result(rows, score, rows.size());
    }

    private static Optional<Integer> parseId(String value) {
        try {
            return value == null ? Optional.empty() : Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
