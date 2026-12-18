package com.skillsync.service;

import com.skillsync.dto.practice.CodingAttemptRequest;
import com.skillsync.dto.practice.CodingAttemptResponse;
import com.skillsync.entity.CodingPracticeAttempt;
import com.skillsync.entity.CodingQuestion;
import com.skillsync.entity.Student;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.CodingPracticeAttemptRepository;
import com.skillsync.repository.CodingQuestionRepository;
import com.skillsync.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CodingPracticeServiceTest {
    @Mock
    private CodingQuestionRepository questions;
    @Mock
    private CodingPracticeAttemptRepository attempts;
    @Mock
    private StudentProfileService profiles;
    @Mock
    private StudentRepository students;
    @InjectMocks
    private CodingPracticeService service;

    @Test
    void storesCodeAsPracticeWithoutReturningItForExecutionOrEvaluation() {
        Student student = new Student();
        student.setId(3L);
        CodingQuestion question = new CodingQuestion();
        question.setId(9L);
        question.setTitle("Pair Sum");
        when(profiles.findOrCreateStudent("student@example.test", "Student")).thenReturn(student);
        when(questions.findByIdAndActiveTrue(9L)).thenReturn(Optional.of(question));
        when(attempts.save(any(CodingPracticeAttempt.class))).thenAnswer(invocation -> {
            CodingPracticeAttempt saved = invocation.getArgument(0);
            saved.setId(17L);
            return saved;
        });

        CodingAttemptResponse response = service.submitAttempt(
                "student@example.test",
                "Student",
                9L,
                new CodingAttemptRequest("Java", "class Solution {}", "Reviewed complexity."));

        assertEquals("SAVED_FOR_REVIEW", response.status());
        assertEquals(17L, response.id());
        verify(attempts).save(org.mockito.ArgumentMatchers.argThat(
                attempt -> "class Solution {}".equals(attempt.getSourceCode())));
    }

    @Test
    void rejectsAttemptsForInactiveOrUnknownQuestions() {
        Student student = new Student();
        when(profiles.findOrCreateStudent("student@example.test", "Student")).thenReturn(student);
        when(questions.findByIdAndActiveTrue(404L)).thenReturn(Optional.empty());

        assertThrows(SkillSyncException.class, () -> service.submitAttempt(
                "student@example.test",
                "Student",
                404L,
                new CodingAttemptRequest("Java", "class Solution {}", null)));
    }
}
