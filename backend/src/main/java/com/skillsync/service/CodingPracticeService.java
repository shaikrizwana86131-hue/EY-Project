package com.skillsync.service;

import com.skillsync.dto.practice.CodingAttemptRequest;
import com.skillsync.dto.practice.CodingAttemptResponse;
import com.skillsync.dto.practice.CodingQuestionResponse;
import com.skillsync.entity.CodingPracticeAttempt;
import com.skillsync.entity.CodingQuestion;
import com.skillsync.entity.Student;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.CodingPracticeAttemptRepository;
import com.skillsync.repository.CodingQuestionRepository;
import com.skillsync.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CodingPracticeService {
    private final CodingQuestionRepository questions;
    private final CodingPracticeAttemptRepository attempts;
    private final StudentProfileService profiles;
    private final StudentRepository students;

    public CodingPracticeService(
            CodingQuestionRepository questions,
            CodingPracticeAttemptRepository attempts,
            StudentProfileService profiles,
            StudentRepository students) {
        this.questions = questions;
        this.attempts = attempts;
        this.profiles = profiles;
        this.students = students;
    }

    @Transactional(readOnly = true)
    public List<CodingQuestionResponse> getQuestions(String topic, String difficulty) {
        return questions.findByActiveTrueOrderByTopicAscTitleAsc().stream()
                .filter(question -> matches(question.getTopic(), topic))
                .filter(question -> matches(question.getDifficulty(), difficulty))
                .map(this::toQuestionResponse)
                .toList();
    }

    @Transactional
    public CodingAttemptResponse submitAttempt(
            String email, String accountName, Long questionId, CodingAttemptRequest request) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        CodingQuestion question = questions.findByIdAndActiveTrue(questionId)
                .orElseThrow(() -> new SkillSyncException("Coding question was not found.", HttpStatus.NOT_FOUND));
        CodingPracticeAttempt attempt = new CodingPracticeAttempt();
        attempt.setStudent(student);
        attempt.setQuestion(question);
        attempt.setLanguage(request.language().trim());
        attempt.setSourceCode(request.sourceCode());
        attempt.setReflection(clean(request.reflection()));
        return toAttemptResponse(attempts.save(attempt));
    }

    @Transactional(readOnly = true)
    public List<CodingAttemptResponse> getAttempts(String email) {
        Student student = students.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new SkillSyncException("Student profile was not found.", HttpStatus.NOT_FOUND));
        return attempts.findTop50ByStudentIdOrderBySubmittedAtDesc(student.getId()).stream()
                .map(this::toAttemptResponse)
                .toList();
    }

    private CodingQuestionResponse toQuestionResponse(CodingQuestion question) {
        return new CodingQuestionResponse(
                question.getId(),
                question.getTitle(),
                question.getTopic(),
                question.getDifficulty(),
                question.getProblemStatement(),
                question.getConstraints(),
                question.getStarterCode());
    }

    private CodingAttemptResponse toAttemptResponse(CodingPracticeAttempt attempt) {
        return new CodingAttemptResponse(
                attempt.getId(),
                attempt.getQuestion().getId(),
                attempt.getQuestion().getTitle(),
                attempt.getLanguage(),
                "SAVED_FOR_REVIEW",
                attempt.getReflection(),
                attempt.getSubmittedAt());
    }

    private boolean matches(String actual, String filter) {
        return filter == null || filter.isBlank() || actual.equalsIgnoreCase(filter.trim());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
