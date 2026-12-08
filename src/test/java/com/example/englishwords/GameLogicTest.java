package com.example.englishwords;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.WordService;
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

    @Test
    void thereAreTenWordsAndEveryExampleContainsItsWord() {
        assertThat(words.all()).hasSize(10);
        for (Word w : words.all()) {
            assertThat(w.exampleWithBlank()).as(w.getTerm()).contains("_____").doesNotContainIgnoringCase(w.getTerm());
        }
    }

    @Test
    void quizOffersFourDistinctOptionsIncludingTheAnswerAndScoresCorrectly() {
        QuizGame quiz = new QuizGame(words);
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
        ScrambleGame game = new ScrambleGame(words);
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
        FillBlankGame game = new FillBlankGame(words);
        game.start();
        game.answer("");
        assertThat(game.getScore()).isZero();
        assertThat(game.getRoundNumber()).isEqualTo(2);
    }

    @Test
    void hangmanWinAndLoseRounds() {
        HangmanGame game = new HangmanGame(words);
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
        MatchingGame game = new MatchingGame(words);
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
}
