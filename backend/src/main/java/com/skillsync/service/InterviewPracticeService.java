package com.skillsync.service;

import com.skillsync.dto.practice.InterviewQuestionResponse;
import com.skillsync.dto.practice.InterviewSessionRequest;
import com.skillsync.dto.practice.InterviewSessionResponse;
import com.skillsync.entity.InterviewPracticeSession;
import com.skillsync.entity.InterviewQuestion;
import com.skillsync.entity.Student;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.InterviewPracticeSessionRepository;
import com.skillsync.repository.InterviewQuestionRepository;
import com.skillsync.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InterviewPracticeService {
    private final InterviewQuestionRepository questions;
    private final InterviewPracticeSessionRepository sessions;
    private final StudentProfileService profiles;
    private final StudentRepository students;
    private final CareerRoleService careerRoles;

    public InterviewPracticeService(
            InterviewQuestionRepository questions,
            InterviewPracticeSessionRepository sessions,
            StudentProfileService profiles,
            StudentRepository students,
            CareerRoleService careerRoles) {
        this.questions = questions;
        this.sessions = sessions;
        this.profiles = profiles;
        this.students = students;
        this.careerRoles = careerRoles;
    }

    @Transactional(readOnly = true)
    public List<InterviewQuestionResponse> getQuestions(String category, Long roleId) {
        if (roleId != null) {
            careerRoles.get(roleId);
        }
        return questions.findByActiveTrueOrderByCategoryAscIdAsc().stream()
                .filter(question -> category == null || category.isBlank()
                        || question.getCategory().equalsIgnoreCase(category.trim()))
                .filter(question -> roleId == null || question.getCareerRole() == null
                        || question.getCareerRole().getId().equals(roleId))
                .map(this::toQuestionResponse)
                .toList();
    }

    @Transactional
    public InterviewSessionResponse submitSession(
            String email, String accountName, Long questionId, InterviewSessionRequest request) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        InterviewQuestion question = questions.findByIdAndActiveTrue(questionId)
                .orElseThrow(() -> new SkillSyncException("Interview question was not found.", HttpStatus.NOT_FOUND));
        InterviewPracticeSession session = new InterviewPracticeSession();
        session.setStudent(student);
        session.setQuestion(question);
        session.setAnswerText(request.answer().trim());
        session.setConfidenceScore(request.confidenceScore());
        session.setReflectionNotes(clean(request.reflectionNotes()));
        return toSessionResponse(sessions.save(session));
    }

    @Transactional(readOnly = true)
    public List<InterviewSessionResponse> getSessions(String email) {
        Student student = students.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new SkillSyncException("Student profile was not found.", HttpStatus.NOT_FOUND));
        return sessions.findTop50ByStudentIdOrderByPracticedAtDesc(student.getId()).stream()
                .map(this::toSessionResponse)
                .toList();
    }

    private InterviewQuestionResponse toQuestionResponse(InterviewQuestion question) {
        return new InterviewQuestionResponse(
                question.getId(),
                question.getCategory(),
                question.getPrompt(),
                question.getSkill() == null ? null : question.getSkill().getId(),
                question.getSkill() == null ? null : question.getSkill().getName(),
                question.getCareerRole() == null ? null : question.getCareerRole().getId(),
                question.getCareerRole() == null ? null : question.getCareerRole().getName());
    }

    private InterviewSessionResponse toSessionResponse(InterviewPracticeSession session) {
        return new InterviewSessionResponse(
                session.getId(),
                session.getQuestion().getId(),
                session.getQuestion().getPrompt(),
                session.getAnswerText(),
                session.getConfidenceScore(),
                session.getReflectionNotes(),
                session.getPracticedAt());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
