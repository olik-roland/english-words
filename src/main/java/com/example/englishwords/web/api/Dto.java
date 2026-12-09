package com.example.englishwords.web.api;

import com.example.englishwords.model.Feedback;
import com.example.englishwords.model.GameInfo;
import com.example.englishwords.model.Score;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;

import java.util.List;

/**
 * The JSON shapes the REST API sends to the Vue frontend and receives from it.
 * Game screens only get what the player may see (for example Hangman does not send the word until the round is over).
 */
public final class Dto {

    private Dto() {
    }

    // ---------- Shared ----------

    /** An error or info message, and optionally the page the frontend should go to. */
    public record Message(String message, String goTo) {
        public static Message of(String message) {
            return new Message(message, null);
        }
    }

    public record ScoreView(int points, int total, int percent) {
        public static ScoreView of(Score score) {
            return score == null ? null : new ScoreView(score.points(), score.total(), score.percent());
        }
    }

    // ---------- Words ----------

    public record WordForm(String term, String partOfSpeech, String meaning, String hungarian, String example) {
        public static final WordForm EMPTY = new WordForm("", "", "", "", "");

        public static WordForm termOnly(String term) {
            return new WordForm(term, "", "", "", "");
        }
    }

    public record TermForm(String term) {
    }

    public record AddWordOptions(List<String> partsOfSpeech, boolean aiReady) {
    }

    /**
     * The answer to "add this word". When {@code word} is set the card was saved;
     * otherwise {@code problems}/{@code note} say what to fix, {@code manual} says whether to show every field,
     * and {@code form} holds the values to show again (for example what the AI suggested).
     */
    public record AddResult(Word word, String message, List<String> problems, String note, boolean manual,
                            WordForm form) {
        public static AddResult added(Word word, String message) {
            return new AddResult(word, message, List.of(), null, false, null);
        }

        public static AddResult fix(boolean manual, List<String> problems, String note, WordForm form) {
            return new AddResult(null, null, problems == null ? List.of() : problems, note, manual, form);
        }
    }

    // ---------- Practice path ----------

    public record ChooseWords(List<Integer> ids) {
    }

    public record StepView(int number, GameInfo game, String status, ScoreView score) {
    }

    public record PracticeView(boolean active, boolean finished, int gamesDone, int wordCount, int needed,
                               List<Word> words, GameInfo currentGame, List<StepView> steps, ScoreView total) {

        public static PracticeView of(PracticeSession p, int wordCount) {
            List<StepView> steps = p.getSteps().stream()
                    .map(s -> new StepView(s.number(), s.game(), s.status().name(), ScoreView.of(s.score())))
                    .toList();
            return new PracticeView(p.isActive(), p.isFinished(), p.getGamesDone(), wordCount,
                    PracticeSession.WORD_COUNT, p.getWords(), p.getCurrentGame(), steps,
                    p.isActive() ? ScoreView.of(p.getTotal()) : null);
        }
    }

    // ---------- Games ----------

    /** Every game answer comes back with the new game state and the practice path (so the step bar can update). */
    public record GameResponse<T>(T game, PracticeView practice) {
    }

    public record Answer(String answer, boolean skip) {
    }

    public record Guess(String letter) {
    }

    /** Quiz, Scramble and Fill in the Blank. {@code question} is null once the game is finished. */
    public record RoundGameView(String key, String title, boolean finished, int roundNumber, int total, int answered,
                                int score, Feedback feedback, ScoreView best, Object question) {
    }

    public record QuizOption(int id, String meaning) {
    }

    public record QuizQuestion(String term, String partOfSpeech, List<QuizOption> options) {
    }

    public record ScrambleQuestion(List<String> letters, String partOfSpeech, String hungarian) {
    }

    public record FillBlankQuestion(String sentence, List<String> wordBank) {
    }

    public record HangmanKey(String letter, boolean used, boolean hit) {
    }

    /** {@code answer} is only filled in once the round is won or lost. */
    public record HangmanView(boolean finished, int roundNumber, int total, int answered, int wins, int livesLeft,
                              String drawing, List<String> masked, List<HangmanKey> keyboard, boolean won,
                              boolean lost, boolean roundOver, String partOfSpeech, String hint, Feedback result,
                              ScoreView best) {
    }

    public record MatchWord(int id, String term) {
    }

    public record MatchMeaning(int id, String hungarian) {
    }

    public record MatchingView(List<MatchWord> words, List<MatchMeaning> meanings, ScoreView best) {
    }

    /** The learner's choices: word id → id of the word whose Hungarian meaning was picked. */
    public record MatchingAnswers(java.util.Map<Integer, Integer> choices) {
    }

    public record MatchRow(String term, String hungarian, String meaning, boolean correct, String chosenHungarian) {
    }

    public record MatchingResultView(List<MatchRow> rows, int score, int total, ScoreView best) {
    }
}
