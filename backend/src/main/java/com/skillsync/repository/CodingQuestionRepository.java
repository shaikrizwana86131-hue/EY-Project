package com.skillsync.repository;

import com.skillsync.entity.CodingQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodingQuestionRepository extends JpaRepository<CodingQuestion, Long> {
    List<CodingQuestion> findByActiveTrueOrderByTopicAscTitleAsc();
    Optional<CodingQuestion> findByIdAndActiveTrue(Long id);
}
