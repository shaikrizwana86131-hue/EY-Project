package com.skillsync.repository;

import com.skillsync.entity.AssessmentQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentQuestionRepository extends JpaRepository<AssessmentQuestion, Long> {
    List<AssessmentQuestion> findByAssessmentId(Long assessmentId);
    List<AssessmentQuestion> findByAssessmentIdOrderByIdAsc(Long assessmentId);
}
