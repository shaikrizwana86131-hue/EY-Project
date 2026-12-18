package com.skillsync.service;

import com.skillsync.dto.assessment.*;
import com.skillsync.entity.*;
import com.skillsync.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssessmentServiceTest {
    @Mock AssessmentRepository assessments;
    @Mock AssessmentQuestionRepository questions;
    @Mock AssessmentResultRepository results;
    @Mock StudentProfileService profiles;
    @Mock SkillService skills;

    private AssessmentService service;
    private Assessment assessment;
    private AssessmentQuestion first;
    private AssessmentQuestion second;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new AssessmentService(assessments, questions, results, profiles, skills);
        Skill skill = new Skill();
        skill.setId(9L);
        skill.setName("Java");
        assessment = new Assessment();
        assessment.setId(4L);
        assessment.setTitle("Java Basics");
        assessment.setActive(true);
        assessment.setSkill(skill);
        first = question(1L, "A");
        second = question(2L, "B");
        student = new Student();
        student.setId(7L);
        student.setEmail("student@campus.edu");
        student.setFullName("Student");
    }

    @Test
    void scoresSubmissionAndUpdatesAssessedSkillWithoutExposingAnswersBeforeSubmit() {
        when(assessments.findById(4L)).thenReturn(Optional.of(assessment));
        when(questions.findByAssessmentIdOrderByIdAsc(4L)).thenReturn(List.of(first, second));
        when(profiles.findOrCreateStudent("student@campus.edu", "Student")).thenReturn(student);
        when(results.save(any(AssessmentResult.class))).thenAnswer(invocation -> {
            AssessmentResult result = invocation.getArgument(0);
            result.setId(12L);
            result.setSubmittedAt(LocalDateTime.now());
            return result;
        });

        AssessmentResponse publicAssessment = service.getActive(4L);
        assertEquals(2, publicAssessment.questions().size());

        AssessmentSubmissionResponse result = service.submit(
                "student@campus.edu",
                "Student",
                4L,
                new AssessmentSubmissionRequest(List.of(
                        new AssessmentAnswerRequest(1L, AnswerOption.A),
                        new AssessmentAnswerRequest(2L, AnswerOption.C))));

        assertEquals(50, result.scorePercent());
        assertEquals(1, result.correctAnswers());
        assertEquals(AnswerOption.A, result.answers().getFirst().correctOption());
        assertEquals("INTERMEDIATE", result.assessedLevel().name());
        verify(skills).recordAssessment(student, assessment.getSkill(), 50);
    }

    @Test
    void rejectsAnswersForQuestionsOutsideAssessment() {
        when(assessments.findById(4L)).thenReturn(Optional.of(assessment));
        when(questions.findByAssessmentIdOrderByIdAsc(4L)).thenReturn(List.of(first, second));

        assertThrows(com.skillsync.exception.SkillSyncException.class, () -> service.submit(
                "student@campus.edu",
                "Student",
                4L,
                new AssessmentSubmissionRequest(List.of(
                        new AssessmentAnswerRequest(1L, AnswerOption.A),
                        new AssessmentAnswerRequest(99L, AnswerOption.B)))));

        verifyNoInteractions(profiles, results, skills);
    }

    private AssessmentQuestion question(Long id, String correctOption) {
        AssessmentQuestion question = new AssessmentQuestion();
        question.setId(id);
        question.setAssessment(assessment);
        question.setPrompt("Question " + id);
        question.setOptionA("A");
        question.setOptionB("B");
        question.setOptionC("C");
        question.setOptionD("D");
        question.setCorrectOption(correctOption);
        question.setExplanation("Explanation");
        return question;
    }
}
