package com.example.englishwords.service;

import com.example.englishwords.model.Word;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Reads and writes the {@code words} table. Spring Data writes the SQL from the method names. */
public interface WordRepository extends JpaRepository<Word, Integer> {

    /** Every word, oldest first. */
    List<Word> findAllByOrderByIdAsc();

    boolean existsByTermIgnoreCase(String term);
}
