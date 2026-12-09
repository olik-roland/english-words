package com.example.englishwords;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The REST API used by the Vue app: choosing words and playing the five games in order. */
@SpringBootTest
@AutoConfigureMockMvc
class WebFlowTest {

    private static final String TEN_IDS = "{\"ids\": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]}";

    @Autowired
    MockMvc mvc;

    private ResultActions postJson(MockHttpSession session, String url, String json) throws Exception {
        return mvc.perform(post(url).session(session).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void everyVuePageAddressServesTheVueApp() throws Exception {
        for (String url : new String[]{"/", "/learn", "/learn/add", "/learn/flashcards", "/practice",
                "/practice/results", "/games/quiz", "/games/hangman"}) {
            mvc.perform(get(url)).andExpect(forwardedUrl("/index.html"));
        }
    }

    @Test
    void gamesNeedChosenWordsFirst() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/api/practice").session(session))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.wordCount").value(10))
                .andExpect(jsonPath("$.steps", hasSize(5)))
                .andExpect(jsonPath("$.steps[0].status").value("LOCKED"));
        for (String game : new String[]{"quiz", "scramble", "matching", "hangman", "fillblank"}) {
            mvc.perform(get("/api/games/" + game).session(session))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("First choose the 10 words you want to practise."))
                    .andExpect(jsonPath("$.goTo").value("/practice"));
        }
        postJson(session, "/api/games/matching", "{\"choices\": {\"1\": 1}}").andExpect(status().isConflict());
        mvc.perform(get("/api/games/nope").session(session)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("There is no game called \"nope\"."));
    }

    @Test
    void exactlyTenWordsMustBeChosen() throws Exception {
        MockHttpSession session = new MockHttpSession();
        postJson(session, "/api/practice", "{\"ids\": [1, 2, 3]}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("You chose 3 words. Please choose exactly 10."));
        postJson(session, "/api/practice", "{\"ids\": [1, 2, 3, 4, 5, 6, 7, 8, 9, 999]}")
                .andExpect(jsonPath("$.message").value("You chose 9 words. Please choose exactly 10."));
        postJson(session, "/api/practice", "{}")
                .andExpect(jsonPath("$.message").value("You chose 0 words. Please choose exactly 10."));
    }

    @Test
    void randomWordsStartTheFirstGame() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/practice/random").session(session))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.words", hasSize(10)))
                .andExpect(jsonPath("$.currentGame.key").value("quiz"));
        mvc.perform(get("/api/games/quiz").session(session))
                .andExpect(jsonPath("$.game.roundNumber").value(1))
                .andExpect(jsonPath("$.game.question.options", hasSize(4)));
    }

    @Test
    void gamesDoNotGiveAwayTheAnswer() throws Exception {
        MockHttpSession session = new MockHttpSession();
        postJson(session, "/api/practice", TEN_IDS);
        // Finish the quiz to unlock Word Scramble
        for (int i = 0; i < 10; i++) {
            postJson(session, "/api/games/quiz/answer", "{\"answer\": \"0\"}");
        }
        mvc.perform(get("/api/games/scramble").session(session))
                .andExpect(jsonPath("$.game.question.letters").isArray())
                .andExpect(jsonPath("$.game.question.hungarian").isString())
                .andExpect(jsonPath("$.game.question.term").doesNotExist());
    }

    @Test
    void theFiveGamesArePlayedInOrderWithTheChosenWords() throws Exception {
        MockHttpSession session = new MockHttpSession();
        postJson(session, "/api/practice", TEN_IDS)
                .andExpect(jsonPath("$.currentGame.key").value("quiz"))
                .andExpect(jsonPath("$.steps[0].status").value("CURRENT"))
                .andExpect(jsonPath("$.steps[1].status").value("LOCKED"));

        // Skipping ahead is not allowed
        mvc.perform(get("/api/games/hangman").session(session))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("🔒 The games go in order. Finish \"Meaning Quiz\" first."))
                .andExpect(jsonPath("$.goTo").value("/games/quiz"));

        // 1. Meaning Quiz: every answer comes back with feedback and the path
        mvc.perform(get("/api/games/quiz").session(session)).andExpect(jsonPath("$.game.total").value(10));
        for (int i = 0; i < 9; i++) {
            postJson(session, "/api/games/quiz/answer", "{\"answer\": \"0\"}")
                    .andExpect(jsonPath("$.game.feedback.correct").value(false));
        }
        postJson(session, "/api/games/quiz/answer", "{\"answer\": \"0\"}")
                .andExpect(jsonPath("$.game.finished").value(true))
                .andExpect(jsonPath("$.game.question").value(nullValue()))
                .andExpect(jsonPath("$.practice.currentGame.key").value("scramble"))
                .andExpect(jsonPath("$.practice.steps[0].status").value("DONE"))
                .andExpect(jsonPath("$.practice.steps[0].score.points").value(0));

        // 2. Word Scramble: skip every word
        skipAll(session, "scramble");

        // 3. Match Up: only the first word is right
        mvc.perform(get("/api/games/matching").session(session))
                .andExpect(jsonPath("$.game.words", hasSize(10)))
                .andExpect(jsonPath("$.game.meanings[0].hungarian").isString());
        postJson(session, "/api/games/matching", "{\"choices\": {\"1\": 1, \"2\": 5}}")
                .andExpect(jsonPath("$.game.score").value(1))
                .andExpect(jsonPath("$.game.total").value(10))
                .andExpect(jsonPath("$.practice.currentGame.key").value("hangman"));

        // 4. Hangman: guessing every letter wins or loses each word; the word is only shown once the round is over
        mvc.perform(get("/api/games/hangman").session(session))
                .andExpect(jsonPath("$.game.result").value(nullValue()))
                .andExpect(jsonPath("$.game.keyboard", hasSize(26)));
        for (int word = 0; word < 10; word++) {
            for (char c = 'A'; c <= 'Z'; c++) {
                postJson(session, "/api/games/hangman/guess", "{\"letter\": \"" + c + "\"}");
            }
            if (word == 0) {
                mvc.perform(get("/api/games/hangman").session(session))
                        .andExpect(jsonPath("$.game.roundOver").value(true))
                        .andExpect(jsonPath("$.game.result.term").isString());
            }
            mvc.perform(post("/api/games/hangman/next").session(session));
        }

        // 5. Fill in the Blank
        skipAll(session, "fillblank");

        mvc.perform(get("/api/practice").session(session))
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.gamesDone").value(5))
                .andExpect(jsonPath("$.currentGame").value(nullValue()))
                .andExpect(jsonPath("$.total.total").value(50))
                .andExpect(jsonPath("$.steps[2].score.percent").value(10));

        // Play again with the same words: back to game 1, later games locked again
        mvc.perform(post("/api/practice/again").session(session))
                .andExpect(jsonPath("$.currentGame.key").value("quiz"))
                .andExpect(jsonPath("$.words", hasSize(10)));
        mvc.perform(get("/api/games/quiz").session(session))
                .andExpect(jsonPath("$.game.finished").value(false))
                .andExpect(jsonPath("$.game.roundNumber").value(1));
        mvc.perform(get("/api/games/scramble").session(session)).andExpect(status().isConflict());
    }

    /** Skips every question of a one-question-per-word game. */
    private void skipAll(MockHttpSession session, String game) throws Exception {
        mvc.perform(get("/api/games/" + game).session(session)).andExpect(status().isOk());
        for (int i = 0; i < 10; i++) {
            postJson(session, "/api/games/" + game + "/answer", "{\"skip\": true}")
                    .andExpect(jsonPath("$.game.answered").value(i + 1));
        }
    }
}
