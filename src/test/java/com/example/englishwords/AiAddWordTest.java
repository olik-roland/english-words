package com.example.englishwords;

import com.example.englishwords.service.WordAiService;
import com.example.englishwords.service.WordAiService.Suggestion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The "type only the English word" flow, with the AI replaced by a mock so no real request is made. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AiAddWordTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    WordAiService ai;

    @BeforeEach
    void aiIsSetUp() {
        when(ai.isConfigured()).thenReturn(true);
    }

    @Test
    void addPageAsksOnlyForTheWord() throws Exception {
        mvc.perform(get("/learn/add"))
                .andExpect(content().string(containsString("Add with AI")))
                .andExpect(content().string(not(containsString("name=\"hungarian\""))));
        mvc.perform(get("/learn/add").param("manual", "true"))
                .andExpect(content().string(containsString("name=\"hungarian\"")));
    }

    @Test
    void aiFillsInTheCard() throws Exception {
        when(ai.suggest("cheerful")).thenReturn(new Suggestion(true, "cheerful", "adjective",
                "Happy and positive.", "vidám, jókedvű", "She gave us a cheerful smile."));

        mvc.perform(post("/learn/add/ai").param("term", " cheerful "))
                .andExpect(redirectedUrl("/learn"));
        mvc.perform(get("/learn"))
                .andExpect(content().string(containsString("The 11 words")))
                .andExpect(content().string(containsString("vidám, jókedvű")))
                .andExpect(content().string(containsString("She gave us a cheerful smile.")));
    }

    @Test
    void invalidOrDuplicateWordIsNotSentToTheAi() throws Exception {
        mvc.perform(post("/learn/add/ai").param("term", "Brave"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("already in the word list")));
        mvc.perform(post("/learn/add/ai").param("term", "ice cream"))
                .andExpect(content().string(containsString("letters A to Z")));
        verify(ai, never()).suggest(anyString());
    }

    @Test
    void notAnEnglishWord() throws Exception {
        when(ai.suggest("freind")).thenReturn(new Suggestion(false, "friend", "noun", "", "", ""));
        mvc.perform(post("/learn/add/ai").param("term", "freind"))
                .andExpect(content().string(containsString("does not look like an English word")))
                .andExpect(content().string(containsString("Did you mean &quot;friend&quot;?")));
    }

    @Test
    void aiFailureFallsBackToTheFullForm() throws Exception {
        when(ai.suggest("cheerful")).thenThrow(new WordAiService.AiException("The free AI limit was reached."));
        mvc.perform(post("/learn/add/ai").param("term", "cheerful"))
                .andExpect(content().string(containsString("The free AI limit was reached.")))
                .andExpect(content().string(containsString("name=\"hungarian\"")))
                .andExpect(content().string(containsString("value=\"cheerful\"")));
    }

    @Test
    void badAiAnswerIsShownForFixing() throws Exception {
        when(ai.suggest("cheerful")).thenReturn(new Suggestion(true, "cheerful", "adjective",
                "Happy.", "vidám", "She smiled at us."));
        mvc.perform(post("/learn/add/ai").param("term", "cheerful"))
                .andExpect(content().string(containsString("must contain the word")))
                .andExpect(content().string(containsString("She smiled at us.")));
    }
}
