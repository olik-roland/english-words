package com.example.englishwords;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebFlowTest {

    @Autowired
    MockMvc mvc;

    @Test
    void everyPageRendersAndGamesNeedChosenWordsFirst() throws Exception {
        MockHttpSession session = new MockHttpSession();
        for (String url : new String[]{"/", "/learn", "/learn/flashcards?card=3", "/practice"}) {
            mvc.perform(get(url).session(session)).andExpect(status().isOk());
        }
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("Choose 10 words")))
                .andExpect(content().string(containsString("Choose your words first")));
        for (String game : new String[]{"quiz", "scramble", "matching", "hangman", "fillblank"}) {
            mvc.perform(get("/games/" + game).session(session))
                    .andExpect(redirectedUrl("/practice"))
                    .andExpect(flash().attribute("message", "First choose the 10 words you want to practise."));
        }
        mvc.perform(post("/games/matching").param("m1", "1").session(session)).andExpect(redirectedUrl("/practice"));
        mvc.perform(get("/games/nope").session(session)).andExpect(status().isNotFound());
        mvc.perform(get("/practice/results").session(session)).andExpect(redirectedUrl("/practice"));
    }

    @Test
    void exactlyTenWordsMustBeChosen() throws Exception {
        mvc.perform(post("/practice").param("ids", "1", "2", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You chose 3 words. Please choose exactly 10.")))
                .andExpect(content().string(containsString("value=\"2\" checked")));
        mvc.perform(post("/practice"))
                .andExpect(content().string(containsString("You chose 0 words.")));
        mvc.perform(post("/practice").param("ids", "1", "2", "3", "4", "5", "6", "7", "8", "9", "999"))
                .andExpect(content().string(containsString("You chose 9 words.")));
    }

    @Test
    void randomWordsStartTheFirstGame() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/practice/random").session(session)).andExpect(redirectedUrl("/games/quiz"));
        mvc.perform(get("/games/quiz").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Question 1 of 10")));
    }

    @Test
    void theFiveGamesArePlayedInOrderWithTheChosenWords() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/practice").session(session)
                        .param("ids", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"))
                .andExpect(redirectedUrl("/games/quiz"));

        // Skipping ahead is not allowed
        mvc.perform(get("/games/hangman").session(session))
                .andExpect(redirectedUrl("/games/quiz"))
                .andExpect(flash().attribute("message", "🔒 The games go in order. Finish \"Meaning Quiz\" first."));

        // 1. Meaning Quiz
        mvc.perform(get("/games/quiz").session(session)).andExpect(content().string(containsString("Question 1 of 10")));
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/games/quiz/answer").param("answer", "0").session(session));
        }
        mvc.perform(get("/games/quiz").session(session))
                .andExpect(content().string(containsString("Game over")))
                .andExpect(content().string(containsString("Next game: 🔀 Word Scramble")));

        // 2. Word Scramble
        playRounds(session, "scramble");
        // 3. Match Up: only the first word is right
        mvc.perform(get("/games/matching").session(session)).andExpect(status().isOk());
        mvc.perform(post("/games/matching").param("m1", "1").session(session))
                .andExpect(content().string(containsString("1 / 10")))
                .andExpect(content().string(containsString("Next game: 🔤 Hangman")));
        // 4. Hangman: guessing every letter wins or loses each word
        mvc.perform(get("/games/hangman").session(session)).andExpect(status().isOk());
        for (int word = 0; word < 10; word++) {
            for (char c = 'A'; c <= 'Z'; c++) {
                mvc.perform(post("/games/hangman/guess").param("letter", String.valueOf(c)).session(session));
            }
            mvc.perform(post("/games/hangman/next").session(session));
        }
        // 5. Fill in the Blank
        playRounds(session, "fillblank");
        mvc.perform(get("/games/fillblank").session(session))
                .andExpect(content().string(containsString("See your results")));

        mvc.perform(get("/practice/results").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You finished all five games")))
                .andExpect(content().string(containsString("/ 50")))
                .andExpect(content().string(containsString("1 / 10 (10%)")));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("See your results")))
                .andExpect(content().string(containsString("Games finished: 5 of 5")));

        // Play again with the same words: back to game 1, later games locked again
        mvc.perform(post("/practice/again").session(session)).andExpect(redirectedUrl("/games/quiz"));
        mvc.perform(get("/games/quiz").session(session))
                .andExpect(content().string(containsString("Question 1 of 10")))
                .andExpect(content().string(not(containsString("Game over"))));
        mvc.perform(get("/games/scramble").session(session)).andExpect(redirectedUrl("/games/quiz"));
    }

    @Test
    void theWordPickerRemembersTheChosenWords() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/practice").session(session).param("ids", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"));
        mvc.perform(get("/practice").session(session))
                .andExpect(content().string(containsString("value=\"10\" checked")));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("Continue: Meaning Quiz")));
    }

    /** Skips every question of a one-question-per-word game. */
    private void playRounds(MockHttpSession session, String game) throws Exception {
        mvc.perform(get("/games/" + game).session(session)).andExpect(status().isOk());
        for (int i = 0; i < 10; i++) {
            MockHttpServletRequestBuilder skip = post("/games/" + game + "/answer").param("skip", "true");
            mvc.perform(skip.session(session)).andExpect(redirectedUrl("/games/" + game));
        }
    }
}
