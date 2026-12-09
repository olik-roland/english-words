package com.example.englishwords.web.api;

import com.example.englishwords.game.FillBlankGame;
import com.example.englishwords.game.HangmanGame;
import com.example.englishwords.game.MatchingGame;
import com.example.englishwords.game.QuizGame;
import com.example.englishwords.game.RoundBasedGame;
import com.example.englishwords.game.ScrambleGame;
import com.example.englishwords.model.Feedback;
import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import com.example.englishwords.service.Progress;
import com.example.englishwords.service.WordService;
import com.example.englishwords.web.api.Dto.Answer;
import com.example.englishwords.web.api.Dto.FillBlankQuestion;
import com.example.englishwords.web.api.Dto.GameResponse;
import com.example.englishwords.web.api.Dto.Guess;
import com.example.englishwords.web.api.Dto.HangmanKey;
import com.example.englishwords.web.api.Dto.HangmanView;
import com.example.englishwords.web.api.Dto.MatchMeaning;
import com.example.englishwords.web.api.Dto.MatchRow;
import com.example.englishwords.web.api.Dto.MatchWord;
import com.example.englishwords.web.api.Dto.MatchingAnswers;
import com.example.englishwords.web.api.Dto.MatchingResultView;
import com.example.englishwords.web.api.Dto.MatchingView;
import com.example.englishwords.web.api.Dto.PracticeView;
import com.example.englishwords.web.api.Dto.QuizOption;
import com.example.englishwords.web.api.Dto.QuizQuestion;
import com.example.englishwords.web.api.Dto.RoundGameView;
import com.example.englishwords.web.api.Dto.ScoreView;
import com.example.englishwords.web.api.Dto.ScrambleQuestion;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * The five games. The game logic and scores stay on the server in session-scoped beans
 * (like JSF managed beans); the Vue app only shows the state and sends the player's moves.
 * Every game checks first that it is the player's turn to play it (see {@link GameLockedException}).
 */
@RestController
@RequestMapping("/api/games")
public class GameApiController {

    /** Quiz, Scramble and Fill in the Blank, keyed by bean name ("quiz", "scramble", "fillblank"). */
    private final Map<String, RoundBasedGame> roundGames;
    private final HangmanGame hangman;
    private final MatchingGame matching;
    private final PracticeSession practice;
    private final Progress progress;
    private final WordService words;

    public GameApiController(Map<String, RoundBasedGame> roundGames, HangmanGame hangman, MatchingGame matching,
                             PracticeSession practice, Progress progress, WordService words) {
        this.roundGames = roundGames;
        this.hangman = hangman;
        this.matching = matching;
        this.practice = practice;
        this.progress = progress;
        this.words = words;
    }

    // ---------- Match Up (declared first: fixed paths win over /{key} anyway) ----------

    @GetMapping("/" + MatchingGame.KEY)
    public GameResponse<MatchingView> matching() {
        GameLockedException.check(practice, MatchingGame.KEY);
        MatchingView view = new MatchingView(
                matching.getWords().stream().map(w -> new MatchWord(w.getId(), w.getTerm())).toList(),
                matching.getMeanings().stream().map(w -> new MatchMeaning(w.getId(), w.getHungarian())).toList(),
                best(MatchingGame.KEY));
        return respond(view);
    }

    @PostMapping("/" + MatchingGame.KEY)
    public GameResponse<MatchingResultView> checkMatching(@RequestBody MatchingAnswers body) {
        GameLockedException.check(practice, MatchingGame.KEY);
        MatchingGame.Result result = matching.check(body.choices() == null ? Map.of() : body.choices());
        progress.record(MatchingGame.KEY, result.score(), result.total());
        practice.complete(MatchingGame.KEY, result.score(), result.total());
        return respond(new MatchingResultView(
                result.rows().stream().map(r -> new MatchRow(r.word().getTerm(), r.word().getHungarian(),
                        r.word().getMeaning(), r.correct(), r.chosen() == null ? null : r.chosen().getHungarian()))
                        .toList(),
                result.score(), result.total(), best(MatchingGame.KEY)));
    }

    // ---------- Hangman ----------

    @GetMapping("/" + HangmanGame.KEY)
    public GameResponse<HangmanView> hangman() {
        GameLockedException.check(practice, HangmanGame.KEY);
        hangman.ensureStarted();
        return respond(hangmanView());
    }

    @PostMapping("/" + HangmanGame.KEY + "/guess")
    public GameResponse<HangmanView> guess(@RequestBody Guess body) {
        GameLockedException.check(practice, HangmanGame.KEY);
        hangman.guess(body.letter());
        return respond(hangmanView());
    }

    @PostMapping("/" + HangmanGame.KEY + "/next")
    public GameResponse<HangmanView> nextWord() {
        GameLockedException.check(practice, HangmanGame.KEY);
        if (hangman.nextWord()) {
            progress.record(HangmanGame.KEY, hangman.getWins(), hangman.getTotal());
            practice.complete(HangmanGame.KEY, hangman.getWins(), hangman.getTotal());
        }
        return respond(hangmanView());
    }

    @PostMapping("/" + HangmanGame.KEY + "/restart")
    public GameResponse<HangmanView> restartHangman() {
        GameLockedException.check(practice, HangmanGame.KEY);
        hangman.start();
        return respond(hangmanView());
    }

    private HangmanView hangmanView() {
        Word word = hangman.getCurrentWord();
        boolean over = !hangman.isFinished() && hangman.isRoundOver();
        return new HangmanView(hangman.isFinished(), hangman.getRoundNumber(), hangman.getTotal(),
                hangman.getAnswered(), hangman.getWins(), hangman.getLivesLeft(), hangman.getDrawing(),
                hangman.getMaskedLetters(),
                hangman.getKeyboard().stream().map(k -> new HangmanKey(k.letter(), k.used(), k.hit())).toList(),
                !hangman.isFinished() && hangman.isWon(), !hangman.isFinished() && hangman.isLost(), over,
                word == null ? null : word.getPartOfSpeech(),
                word == null ? null : word.getMeaning(),
                over ? Feedback.of(hangman.isWon(), word) : null,
                best(HangmanGame.KEY));
    }

    // ---------- Meaning Quiz, Word Scramble, Fill in the Blank ----------

    @GetMapping("/{key}")
    public GameResponse<RoundGameView> show(@PathVariable String key) {
        RoundBasedGame game = roundGame(key);
        GameLockedException.check(practice, key);
        game.ensureStarted();
        return respond(roundView(game));
    }

    @PostMapping("/{key}/answer")
    public GameResponse<RoundGameView> answer(@PathVariable String key, @RequestBody Answer body) {
        RoundBasedGame game = roundGame(key);
        GameLockedException.check(practice, key);
        game.ensureStarted();
        boolean finished = game.answer(body.skip() || body.answer() == null ? "" : body.answer());
        if (finished) {
            progress.record(key, game.getScore(), game.getTotal());
            practice.complete(key, game.getScore(), game.getTotal());
        }
        return respond(roundView(game));
    }

    @PostMapping("/{key}/restart")
    public GameResponse<RoundGameView> restart(@PathVariable String key) {
        RoundBasedGame game = roundGame(key);
        GameLockedException.check(practice, key);
        game.start();
        return respond(roundView(game));
    }

    private RoundGameView roundView(RoundBasedGame game) {
        Object question = game.isFinished() ? null : question(game);
        return new RoundGameView(game.getKey(), game.getTitle(), game.isFinished(), game.getRoundNumber(),
                game.getTotal(), game.getAnswered(), game.getScore(), game.takeFeedback(), best(game.getKey()),
                question);
    }

    /** What the player sees for the current round. The Scramble and Fill in the Blank answers are not sent. */
    private static Object question(RoundBasedGame game) {
        Word word = game.getCurrentWord();
        if (game instanceof QuizGame quiz) {
            return new QuizQuestion(word.getTerm(), word.getPartOfSpeech(),
                    quiz.getOptions().stream().map(o -> new QuizOption(o.getId(), o.getMeaning())).toList());
        }
        if (game instanceof ScrambleGame scramble) {
            return new ScrambleQuestion(scramble.getLetters(), word.getPartOfSpeech(), word.getHungarian());
        }
        if (game instanceof FillBlankGame fill) {
            return new FillBlankQuestion(fill.getSentence(),
                    fill.getWordBank().stream().map(w -> w.getTerm().toLowerCase()).toList());
        }
        throw new IllegalStateException("Unknown game " + game.getKey());
    }

    private RoundBasedGame roundGame(String key) {
        RoundBasedGame game = roundGames.get(key);
        if (game == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no game called \"" + key + "\".");
        }
        return game;
    }

    // ---------- Shared ----------

    private ScoreView best(String key) {
        return ScoreView.of(progress.getBest().get(key));
    }

    private <T> GameResponse<T> respond(T game) {
        return new GameResponse<>(game, PracticeView.of(practice, words.count()));
    }
}
