package com.example.englishwords;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.WordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Adding words changes the shared word list, so the Spring context is thrown away after each test. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AddWordTest {

    @Autowired
    MockMvc mvc;

    @Test
    void validWordIsAddedAndUsableByTheGames() {
        WordService words = new WordService();
        Word added = words.add(" cheerful ", "adjective", "Happy and positive.", "She gave us a cheerful smile.");

        assertThat(added.id()).isEqualTo(11);
        assertThat(added.term()).isEqualTo("Cheerful");
        assertThat(words.count()).isEqualTo(11);
        assertThat(added.exampleWithBlank()).isEqualTo("She gave us a _____ smile.");
    }

    @Test
    void invalidWordsAreRejected() {
        WordService words = new WordService();
        assertThat(words.validate("", "", "", "")).hasSize(4);
        assertThat(words.validate("ice cream", "noun", "A cold dessert.", "I like ice cream."))
                .anyMatch(p -> p.contains("letters A to Z"));
        assertThat(words.validate("brave", "adjective", "x", "Be brave."))
                .anyMatch(p -> p.contains("already"));
        assertThat(words.validate("Cheerful", "adjective", "Happy.", "She smiled."))
                .anyMatch(p -> p.contains("must contain"));
        assertThat(words.validate("Cheerful", "thing", "Happy.", "A cheerful day."))
                .anyMatch(p -> p.contains("part of speech"));
        assertThatThrownBy(() -> words.add("", "", "", "")).isInstanceOf(IllegalArgumentException.class);
        assertThat(words.count()).isEqualTo(10);
    }

    @Test
    void addingAWordThroughTheFormShowsItInTheList() throws Exception {
        mvc.perform(get("/learn/add")).andExpect(status().isOk());
        mvc.perform(post("/learn/add")
                        .param("term", "Cheerful").param("partOfSpeech", "adjective")
                        .param("meaning", "Happy and positive.").param("example", "She gave us a cheerful smile."))
                .andExpect(redirectedUrl("/learn"))
                .andExpect(flash().attribute("added", "Cheerful"));
        mvc.perform(get("/learn"))
                .andExpect(content().string(containsString("The 11 words")))
                .andExpect(content().string(containsString("She gave us a cheerful smile.")));
    }

    @Test
    void invalidFormIsShownAgainWithProblemsAndInput() throws Exception {
        mvc.perform(post("/learn/add").param("term", "Cheerful").param("example", "No word here."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Please enter the meaning.")))
                .andExpect(content().string(containsString("value=\"Cheerful\"")));
    }
}
