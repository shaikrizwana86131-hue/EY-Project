package com.skillsync.repository;

import com.skillsync.entity.CodingPracticeAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingPracticeAttemptRepository extends JpaRepository<CodingPracticeAttempt, Long> {
    List<CodingPracticeAttempt> findTop50ByStudentIdOrderBySubmittedAtDesc(Long studentId);
}
