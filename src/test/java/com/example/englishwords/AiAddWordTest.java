package com.example.englishwords;

import com.example.englishwords.service.WordAiService;
import com.example.englishwords.service.WordAiService.Suggestion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

    private ResultActions addWithAi(String term) throws Exception {
        return mvc.perform(post("/api/words/ai").contentType(MediaType.APPLICATION_JSON)
                .content("{\"term\": \"" + term + "\"}"));
    }

    @Test
    void optionsSayTheAiIsReady() throws Exception {
        mvc.perform(get("/api/words/options")).andExpect(jsonPath("$.aiReady").value(true));
    }

    @Test
    void aiFillsInTheCard() throws Exception {
        when(ai.suggest("cheerful")).thenReturn(new Suggestion(true, "cheerful", "adjective",
                "Happy and positive.", "vidám, jókedvű", "She gave us a cheerful smile."));

        addWithAi(" cheerful ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message", containsString("was added with AI")))
                .andExpect(jsonPath("$.word.term").value("Cheerful"));
        mvc.perform(get("/api/words"))
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[10].hungarian").value("vidám, jókedvű"))
                .andExpect(jsonPath("$[10].example").value("She gave us a cheerful smile."));
    }

    @Test
    void invalidOrDuplicateWordIsNotSentToTheAi() throws Exception {
        addWithAi("Brave")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems[0]", containsString("already in the word list")))
                .andExpect(jsonPath("$.manual").value(false));
        addWithAi("ice cream").andExpect(jsonPath("$.problems[0]", containsString("letters A to Z")));
        verify(ai, never()).suggest(anyString());
    }

    @Test
    void notAnEnglishWord() throws Exception {
        when(ai.suggest("freind")).thenReturn(new Suggestion(false, "friend", "noun", "", "", ""));
        addWithAi("freind")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems[0]", containsString("does not look like an English word")))
                .andExpect(jsonPath("$.problems[0]", containsString("Did you mean \"friend\"?")));
    }

    @Test
    void aiFailureFallsBackToTheFullForm() throws Exception {
        when(ai.suggest("cheerful")).thenThrow(new WordAiService.AiException("The free AI limit was reached."));
        addWithAi("cheerful")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.note").value("The free AI limit was reached."))
                .andExpect(jsonPath("$.manual").value(true))
                .andExpect(jsonPath("$.form.term").value("cheerful"));
    }

    @Test
    void badAiAnswerIsShownForFixing() throws Exception {
        when(ai.suggest("cheerful")).thenReturn(new Suggestion(true, "cheerful", "adjective",
                "Happy.", "vidám", "She smiled at us."));
        addWithAi("cheerful")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems", hasItem(containsString("must contain the word"))))
                .andExpect(jsonPath("$.manual").value(true))
                .andExpect(jsonPath("$.form.example").value("She smiled at us."));
    }
}
