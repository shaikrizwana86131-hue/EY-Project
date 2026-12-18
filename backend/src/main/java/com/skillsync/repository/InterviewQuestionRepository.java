package com.skillsync.repository;

import com.skillsync.entity.InterviewQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestion, Long> {
    List<InterviewQuestion> findByActiveTrueOrderByCategoryAscIdAsc();
    List<InterviewQuestion> findByActiveTrueAndCareerRoleIdOrderByCategoryAscIdAsc(Long careerRoleId);
    Optional<InterviewQuestion> findByIdAndActiveTrue(Long id);
}
