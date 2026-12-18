package com.skillsync.service;

import com.skillsync.dto.progress.PlacementReadinessResponse;
import com.skillsync.dto.progress.StudentProgressResponse;
import com.skillsync.entity.*;
import com.skillsync.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class StudentProgressService {
    private final StudentSkillRepository studentSkills;
    private final AssessmentResultRepository assessmentResults;
    private final LearningRoadmapRepository roadmaps;
    private final RoadmapMilestoneRepository milestones;
    private final StudentCareerPreferenceRepository preferences;
    private final StudentProfileService profiles;
    private final SkillGapService skillGaps;

    public StudentProgressService(
            StudentSkillRepository studentSkills,
            AssessmentResultRepository assessmentResults,
            LearningRoadmapRepository roadmaps,
            RoadmapMilestoneRepository milestones,
            StudentCareerPreferenceRepository preferences,
            StudentProfileService profiles,
            SkillGapService skillGaps) {
        this.studentSkills = studentSkills;
        this.assessmentResults = assessmentResults;
        this.roadmaps = roadmaps;
        this.milestones = milestones;
        this.preferences = preferences;
        this.profiles = profiles;
        this.skillGaps = skillGaps;
    }

    @Transactional
    public StudentProgressResponse getProgress(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        List<StudentSkill> trackedSkills = studentSkills.findByStudentId(student.getId());
        List<AssessmentResult> results = assessmentResults.findByStudentIdOrderBySubmittedAtDesc(student.getId());
        List<LearningRoadmap> studentRoadmaps = roadmaps.findByStudentId(student.getId());
        int totalMilestones = 0;
        int completedMilestones = 0;
        int activeRoadmaps = 0;
        for (LearningRoadmap roadmap : studentRoadmaps) {
            if ("ACTIVE".equals(roadmap.getStatus())) {
                activeRoadmaps++;
            }
            List<RoadmapMilestone> roadmapItems =
                    milestones.findByRoadmapIdOrderBySequenceNumberAsc(roadmap.getId());
            totalMilestones += roadmapItems.size();
            completedMilestones += (int) roadmapItems.stream()
                    .filter(item -> "COMPLETED".equals(item.getCompletionStatus()))
                    .count();
        }
        int completionPercent = totalMilestones == 0
                ? 0
                : Math.round(completedMilestones * 100.0f / totalMilestones);

        return new StudentProgressResponse(
                profiles.getProfile(email, accountName).profileCompletionPercent(),
                trackedSkills.size(),
                (int) trackedSkills.stream().filter(item -> item.getAssessedLevel() != null).count(),
                results.size(),
                averageScore(results),
                activeRoadmaps,
                completedMilestones,
                totalMilestones,
                completionPercent);
    }

    @Transactional
    public PlacementReadinessResponse getReadiness(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        int profileScore = profiles.getProfile(email, accountName).profileCompletionPercent();
        List<StudentCareerPreference> preferredRoles = preferences
                .findByStudentIdOrderByPriorityOrderAsc(student.getId());
        String roleName = null;
        BigDecimal skillCoverage = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (!preferredRoles.isEmpty()) {
            CareerRole role = preferredRoles.getFirst().getCareerRole();
            roleName = role.getName();
            skillCoverage = skillGaps.preview(email, accountName, role.getId()).coverageScore();
        }
        double assessmentAverage = averageScore(
                assessmentResults.findByStudentIdOrderBySubmittedAtDesc(student.getId()));

        List<LearningRoadmap> studentRoadmaps = roadmaps.findByStudentId(student.getId());
        int totalMilestones = 0;
        int completedMilestones = 0;
        for (LearningRoadmap roadmap : studentRoadmaps) {
            List<RoadmapMilestone> roadmapItems =
                    milestones.findByRoadmapIdOrderBySequenceNumberAsc(roadmap.getId());
            totalMilestones += roadmapItems.size();
            completedMilestones += (int) roadmapItems.stream()
                    .filter(item -> "COMPLETED".equals(item.getCompletionStatus()))
                    .count();
        }
        int roadmapScore = totalMilestones == 0
                ? 0
                : Math.round(completedMilestones * 100.0f / totalMilestones);

        BigDecimal score = BigDecimal.valueOf(
                        profileScore * 0.25
                                + skillCoverage.doubleValue() * 0.50
                                + assessmentAverage * 0.15
                                + roadmapScore * 0.10)
                .setScale(2, RoundingMode.HALF_UP);
        String band = score.doubleValue() >= 80 ? "READY"
                : score.doubleValue() >= 60 ? "NEAR_READY"
                : score.doubleValue() >= 35 ? "DEVELOPING"
                : "FOUNDATION";
        return new PlacementReadinessResponse(
                score,
                band,
                roleName,
                profileScore,
                preferredRoles.isEmpty() ? null : skillCoverage,
                assessmentAverage,
                roadmapScore,
                "A progress indicator based on profile (25%), target-role skill coverage (50%), "
                        + "assessment average (15%), and roadmap completion (10%); it is not a hiring prediction.");
    }

    private double averageScore(List<AssessmentResult> results) {
        return results.isEmpty()
                ? 0.0
                : BigDecimal.valueOf(results.stream().mapToInt(AssessmentResult::getScorePercent).average().orElse(0.0))
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();
    }
}
