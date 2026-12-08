package com.example.englishwords;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebFlowTest {

    @Autowired
    MockMvc mvc;

    @Test
    void everyPageRenders() throws Exception {
        MockHttpSession session = new MockHttpSession();
        for (String url : new String[]{"/", "/learn", "/learn/flashcards?card=3", "/games/quiz",
                "/games/scramble", "/games/matching", "/games/hangman", "/games/fillblank"}) {
            mvc.perform(get(url).session(session)).andExpect(status().isOk());
        }
        mvc.perform(get("/games/nope").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void playingAQuizToTheEndShowsTheScoreOnTheHomePage() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/games/quiz").session(session)).andExpect(status().isOk());
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/games/quiz/answer").param("answer", "0").session(session))
                    .andExpect(redirectedUrl("/games/quiz"));
        }
        mvc.perform(get("/games/quiz").session(session))
                .andExpect(content().string(containsString("Game over")));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("Best: 0 / 10")));
    }

    @Test
    void matchingResultsPage() throws Exception {
        mvc.perform(post("/games/matching").param("m1", "1").param("m2", "5"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1 / 10")));
    }
}
