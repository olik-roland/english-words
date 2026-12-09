package com.example.englishwords;

import com.example.englishwords.model.Word;
import com.example.englishwords.service.WordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Adding and deleting words changes the database, so each test gets a fresh Spring context (and a fresh in-memory database). */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AddWordTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    WordService words;

    @Test
    void validWordIsAddedAndUsableByTheGames() {
        Word added = words.add(" cheerful ", "adjective", "Happy and positive.", "vidám",
                "She gave us a cheerful smile.");

        assertThat(added.getId()).isEqualTo(11);
        assertThat(added.getTerm()).isEqualTo("Cheerful");
        assertThat(added.getHungarian()).isEqualTo("vidám");
        assertThat(words.count()).isEqualTo(11);
        assertThat(added.exampleWithBlank()).isEqualTo("She gave us a _____ smile.");
    }

    @Test
    void invalidWordsAreRejected() {
        assertThat(words.validate("", "", "", "", "")).hasSize(5);
        assertThat(words.validate("ice cream", "noun", "A cold dessert.", "fagylalt", "I like ice cream."))
                .anyMatch(p -> p.contains("letters A to Z"));
        assertThat(words.validate("brave", "adjective", "x", "bátor", "Be brave."))
                .anyMatch(p -> p.contains("already"));
        assertThat(words.validate("Cheerful", "adjective", "Happy.", "vidám", "She smiled."))
                .anyMatch(p -> p.contains("must contain"));
        assertThat(words.validate("Cheerful", "thing", "Happy.", "vidám", "A cheerful day."))
                .anyMatch(p -> p.contains("part of speech"));
        assertThat(words.validate("Cheerful", "adjective", "Happy.", " ", "A cheerful day."))
                .containsExactly("Please enter the Hungarian meaning.");
        assertThatThrownBy(() -> words.add("", "", "", "", "")).isInstanceOf(IllegalArgumentException.class);
        assertThat(words.count()).isEqualTo(10);
    }

    @Test
    void deleteClearAndRestore() {
        assertThat(words.delete(3)).map(Word::getTerm).contains("Brave");
        assertThat(words.delete(3)).isEmpty();
        assertThat(words.count()).isEqualTo(9);

        words.clear();
        assertThat(words.isEmpty()).isTrue();

        words.restoreDefaults();
        assertThat(words.count()).isEqualTo(10);
        Word added = words.add("Cheerful", "adjective", "Happy.", "vidám", "A cheerful day.");
        assertThat(added.getId()).as("ids are never reused").isGreaterThan(20);
    }

    @Test
    void addingAWordThroughTheApiShowsItInTheList() throws Exception {
        mvc.perform(get("/api/words/options"))
                .andExpect(jsonPath("$.partsOfSpeech", hasItem("adjective")));
        mvc.perform(post("/api/words").contentType(MediaType.APPLICATION_JSON).content("""
                        {"term": "Cheerful", "partOfSpeech": "adjective", "meaning": "Happy and positive.",
                         "hungarian": "vidám, jókedvű", "example": "She gave us a cheerful smile."}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("\"Cheerful\" was added to your cards."))
                .andExpect(jsonPath("$.word.id").value(11));
        mvc.perform(get("/api/words"))
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[10].hungarian").value("vidám, jókedvű"))
                .andExpect(jsonPath("$[10].example").value("She gave us a cheerful smile."));
    }

    @Test
    void invalidWordComesBackWithProblemsAndInput() throws Exception {
        mvc.perform(post("/api/words").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"term\": \"Cheerful\", \"example\": \"No word here.\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problems", hasItem("Please enter the English meaning.")))
                .andExpect(jsonPath("$.problems", hasItem("Please enter the Hungarian meaning.")))
                .andExpect(jsonPath("$.manual").value(true))
                .andExpect(jsonPath("$.form.term").value("Cheerful"));
    }

    @Test
    void deletingClearingAndRestoringThroughTheApi() throws Exception {
        mvc.perform(delete("/api/words/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("\"Brave\" was deleted."));
        mvc.perform(delete("/api/words/3")).andExpect(status().isNotFound());
        mvc.perform(get("/api/words"))
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$[*].term", not(hasItem("Brave"))));

        mvc.perform(delete("/api/words")).andExpect(jsonPath("$.message").value("All words were deleted."));
        mvc.perform(get("/api/words")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/practice")).andExpect(jsonPath("$.wordCount").value(0));
        mvc.perform(post("/api/practice/random")).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("You need at least 10 words in your word list to practise."));

        mvc.perform(post("/api/words/restore")).andExpect(jsonPath("$.message").value("The starter words are back."));
        mvc.perform(get("/api/words")).andExpect(jsonPath("$", hasSize(10)));
    }
}
