package com.example.englishwords.game;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.PracticeSession;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.List;

/** Game 5: type the missing word into an example sentence. */
@Component(FillBlankGame.KEY)
@SessionScope
public class FillBlankGame extends RoundBasedGame {

    public static final String KEY = "fillblank";

    public FillBlankGame(PracticeSession practice) {
        super(practice);
    }

    @Override
    public String getKey() {
        return KEY;
    }

    @Override
    public String getTitle() {
        return "Fill in the Blank";
    }

    @Override
    protected boolean isCorrect(Word word, String answer) {
        return word.matches(answer);
    }

    public String getSentence() {
        Word word = getCurrentWord();
        return word == null ? "" : word.exampleWithBlank();
    }

    /** The chosen words, in a fixed order, shown as a word bank under the sentence. */
    public List<Word> getWordBank() {
        return practice.getWords();
    }
}
