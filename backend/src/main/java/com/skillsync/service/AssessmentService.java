package com.skillsync.service;

import com.skillsync.dto.assessment.*;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


@Service
public class AssessmentService {
    private final AssessmentRepository assessments;
    private final AssessmentQuestionRepository questions;
    private final AssessmentResultRepository results;
    private final StudentProfileService profiles;
    private final SkillService skills;

    public AssessmentService(
            AssessmentRepository assessments,
            AssessmentQuestionRepository questions,
            AssessmentResultRepository results,
            StudentProfileService profiles,
            SkillService skills) {
        this.assessments = assessments;
        this.questions = questions;
        this.results = results;
        this.profiles = profiles;
        this.skills = skills;
    }

    @Transactional(readOnly = true)
    public List<AssessmentResponse> listActive() {
        return assessments.findByActiveTrueOrderByTitleAsc().stream()
                .map(assessment -> toAssessmentResponse(assessment, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public AssessmentResponse getActive(Long assessmentId) {
        return toAssessmentResponse(findActiveAssessment(assessmentId), true);
    }

    @Transactional
    public AssessmentSubmissionResponse submit(
            String email, String accountName, Long assessmentId, AssessmentSubmissionRequest request) {
        Assessment assessment = findActiveAssessment(assessmentId);
        List<AssessmentQuestion> assessmentQuestions = questions.findByAssessmentIdOrderByIdAsc(assessmentId);
        if (assessmentQuestions.isEmpty()) {
            throw new SkillSyncException("This assessment has no questions.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Map<Long, AssessmentAnswerRequest> submittedAnswers = new HashMap<>();
        for (AssessmentAnswerRequest answer : request.answers()) {
            if (submittedAnswers.putIfAbsent(answer.questionId(), answer) != null) {
                throw new SkillSyncException("Each question can be answered only once.", HttpStatus.BAD_REQUEST);
            }
        }
        Set<Long> validQuestionIds = new HashSet<>();
        assessmentQuestions.forEach(question -> validQuestionIds.add(question.getId()));
        if (!validQuestionIds.equals(submittedAnswers.keySet())) {
            throw new SkillSyncException(
                    "Submit one answer for every question in this assessment.", HttpStatus.BAD_REQUEST);
        }

        int correctAnswers = 0;
        List<AssessmentAnswerResult> answerResults = new java.util.ArrayList<>();
        for (AssessmentQuestion question : assessmentQuestions) {
            AssessmentAnswerRequest answer = submittedAnswers.get(question.getId());
            AnswerOption correctOption = parseOption(question.getCorrectOption());
            boolean correct = correctOption == answer.selectedOption();
            if (correct) {
                correctAnswers++;
            }
            answerResults.add(new AssessmentAnswerResult(
                    question.getId(),
                    answer.selectedOption(),
                    correctOption,
                    correct,
                    question.getExplanation()));
        }

        int totalQuestions = assessmentQuestions.size();
        int scorePercent = Math.round(correctAnswers * 100.0f / totalQuestions);
        Student student = profiles.findOrCreateStudent(email, accountName);
        AssessmentResult result = new AssessmentResult();
        result.setStudent(student);
        result.setAssessment(assessment);
        result.setScorePercent(scorePercent);
        result.setCorrectAnswers(correctAnswers);
        result.setTotalQuestions(totalQuestions);
        result = results.save(result);
        if (assessment.getSkill() != null) {
            skills.recordAssessment(student, assessment.getSkill(), scorePercent);
        }

        return new AssessmentSubmissionResponse(
                result.getId(),
                assessment.getId(),
                assessment.getTitle(),
                scorePercent,
                correctAnswers,
                totalQuestions,
                assessment.getSkill() == null
                        ? null
                        : com.skillsync.dto.skill.ProficiencyLevel.fromAssessmentPercent(scorePercent),
                result.getSubmittedAt(),
                answerResults);
    }

    @Transactional
    public List<AssessmentHistoryItem> history(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return results.findByStudentIdOrderBySubmittedAtDesc(student.getId()).stream()
                .map(result -> new AssessmentHistoryItem(
                        result.getId(),
                        result.getAssessment().getId(),
                        result.getAssessment().getTitle(),
                        result.getScorePercent(),
                        result.getCorrectAnswers(),
                        result.getTotalQuestions(),
                        result.getSubmittedAt()))
                .toList();
    }

    private Assessment findActiveAssessment(Long assessmentId) {
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new SkillSyncException("Assessment was not found.", HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(assessment.getActive())) {
            throw new SkillSyncException("Assessment is not active.", HttpStatus.NOT_FOUND);
        }
        return assessment;
    }

    private AssessmentResponse toAssessmentResponse(Assessment assessment, boolean includeQuestions) {
        List<AssessmentQuestionResponse> items = includeQuestions
                ? questions.findByAssessmentIdOrderByIdAsc(assessment.getId()).stream()
                        .map(question -> new AssessmentQuestionResponse(
                                question.getId(),
                                question.getPrompt(),
                                question.getOptionA(),
                                question.getOptionB(),
                                question.getOptionC(),
                                question.getOptionD()))
                        .toList()
                : List.of();
        Skill skill = assessment.getSkill();
        return new AssessmentResponse(
                assessment.getId(),
                assessment.getTitle(),
                assessment.getCategory(),
                assessment.getDifficulty(),
                assessment.getDurationMinutes(),
                assessment.getDescription(),
                skill == null ? null : skill.getId(),
                skill == null ? null : skill.getName(),
                items);
    }

    private AnswerOption parseOption(String option) {
        try {
            return AnswerOption.valueOf(option.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Assessment contains an invalid correct option.", exception);
        }
    }
}
