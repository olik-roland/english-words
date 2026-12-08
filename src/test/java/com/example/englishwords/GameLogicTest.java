package com.example.englishwords;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import com.example.englishwords.service.WordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class GameLogicTest {

    @Autowired
    WordService words;

    /** The learner chose all ten starter words. */
    PracticeSession practice;

    @BeforeEach
    void chooseWords() {
        practice = new PracticeSession();
        practice.start(words.all());
    }

    @Test
    void thereAreTenWordsAndEveryExampleContainsItsWord() {
        assertThat(words.all()).hasSize(10);
        for (Word w : words.all()) {
            assertThat(w.exampleWithBlank()).as(w.getTerm()).contains("_____").doesNotContainIgnoringCase(w.getTerm());
        }
    }

    @Test
    void quizOffersFourDistinctOptionsIncludingTheAnswerAndScoresCorrectly() {
        QuizGame quiz = new QuizGame(practice);
        quiz.start();
        for (int i = 0; i < 10; i++) {
            Word current = quiz.getCurrentWord();
            assertThat(quiz.getOptions()).hasSize(4).doesNotHaveDuplicates().contains(current);
            String answer = i % 2 == 0 ? String.valueOf(current.getId()) : "wrong";
            boolean finished = quiz.answer(answer);
            assertThat(finished).isEqualTo(i == 9);
        }
        assertThat(quiz.isFinished()).isTrue();
        assertThat(quiz.getScore()).isEqualTo(5);
        assertThat(quiz.answer("1")).isFalse();
    }

    @Test
    void scrambleAcceptsAnswersInAnyCaseAndNeverShowsTheWordUnscrambled() {
        ScrambleGame game = new ScrambleGame(practice);
        game.start();
        Word current = game.getCurrentWord();
        assertThat(String.join("", game.getLetters())).isNotEqualTo(current.getTerm().toUpperCase());
        game.answer("  " + current.getTerm().toLowerCase() + " ");
        assertThat(game.getScore()).isEqualTo(1);
        assertThat(game.takeFeedback().correct()).isTrue();
        assertThat(game.takeFeedback()).isNull();
    }

    @Test
    void fillBlankSkipCountsAsWrong() {
        FillBlankGame game = new FillBlankGame(practice);
        game.start();
        game.answer("");
        assertThat(game.getScore()).isZero();
        assertThat(game.getRoundNumber()).isEqualTo(2);
    }

    @Test
    void hangmanWinAndLoseRounds() {
        HangmanGame game = new HangmanGame(practice);
        game.start();
        String target = game.getCurrentWord().getTerm().toUpperCase();
        target.chars().forEach(c -> game.guess(String.valueOf((char) c)));
        assertThat(game.isWon()).isTrue();
        assertThat(game.getWins()).isEqualTo(1);
        game.guess("Z"); // ignored once the round is over
        assertThat(game.getWins()).isEqualTo(1);

        assertThat(game.nextWord()).isFalse();
        String next = game.getCurrentWord().getTerm().toUpperCase();
        // guess letters that are not in the word until all six lives are gone
        for (char c = 'A'; c <= 'Z' && !game.isLost(); c++) {
            if (next.indexOf(c) < 0) {
                game.guess(String.valueOf(c));
            }
        }
        assertThat(game.isLost()).isTrue();
        assertThat(String.join("", game.getMaskedLetters())).isEqualTo(next);
    }

    @Test
    void matchingMarksEachPair() {
        MatchingGame game = new MatchingGame(practice);
        Map<String, String> choices = new HashMap<>();
        for (Word w : words.all()) {
            choices.put("m" + w.getId(), String.valueOf(w.getId()));
        }
        choices.put("m1", "2");
        choices.remove("m3");
        MatchingGame.Result result = game.check(choices);
        assertThat(result.score()).isEqualTo(8);
        assertThat(result.total()).isEqualTo(10);
    }

    @Test
    void practicePathUnlocksTheGamesOneByOne() {
        assertThat(practice.isUnlocked(QuizGame.KEY)).isTrue();
        assertThat(practice.isUnlocked(ScrambleGame.KEY)).isFalse();

        practice.complete(ScrambleGame.KEY, 10, 10); // not its turn yet: ignored
        assertThat(practice.getGamesDone()).isZero();

        practice.complete(QuizGame.KEY, 7, 10);
        assertThat(practice.isUnlocked(ScrambleGame.KEY)).isTrue();
        assertThat(practice.getCurrentGame().key()).isEqualTo(ScrambleGame.KEY);

        practice.complete(QuizGame.KEY, 10, 10); // playing an earlier game again does not change the path
        assertThat(practice.getTotalPoints()).isEqualTo(7);

        practice.complete(ScrambleGame.KEY, 5, 10);
        practice.complete(MatchingGame.KEY, 10, 10);
        practice.complete(HangmanGame.KEY, 3, 10);
        practice.complete(FillBlankGame.KEY, 9, 10);
        assertThat(practice.isFinished()).isTrue();
        assertThat(practice.getCurrentGame()).isNull();
        assertThat(practice.getTotal().points()).isEqualTo(34);
        assertThat(practice.getTotal().total()).isEqualTo(50);

        int version = practice.getVersion();
        practice.restart();
        assertThat(practice.getVersion()).isGreaterThan(version);
        assertThat(practice.getGamesDone()).isZero();
        assertThat(practice.getWords()).hasSize(10);
    }

    @Test
    void gamesStartOverWhenNewWordsAreChosen() {
        QuizGame quiz = new QuizGame(practice);
        quiz.ensureStarted();
        quiz.answer("0");
        assertThat(quiz.getAnswered()).isEqualTo(1);

        practice.start(words.all().subList(0, 5));
        assertThat(quiz.answer("0")).as("an answer from the old game is ignored").isFalse();
        quiz.ensureStarted();
        assertThat(quiz.getAnswered()).isZero();
        assertThat(quiz.getTotal()).isEqualTo(5);
    }
}
