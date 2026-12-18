package com.skillsync.repository;

import com.skillsync.entity.InterviewPracticeSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewPracticeSessionRepository extends JpaRepository<InterviewPracticeSession, Long> {
    List<InterviewPracticeSession> findTop50ByStudentIdOrderByPracticedAtDesc(Long studentId);
}
