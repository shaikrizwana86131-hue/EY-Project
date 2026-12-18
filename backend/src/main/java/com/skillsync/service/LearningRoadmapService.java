package com.skillsync.service;

import com.skillsync.dto.learning.*;
import com.skillsync.dto.skill.SkillGapAnalysisResponse;
import com.skillsync.dto.skill.SkillGapItemResponse;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class LearningRoadmapService {
    private final LearningRoadmapRepository roadmaps;
    private final RoadmapMilestoneRepository milestones;
    private final LearningResourceRepository resources;
    private final SkillRepository skills;
    private final StudentProfileService profiles;
    private final CareerRoleRepository careerRoles;
    private final SkillGapService skillGaps;

    public LearningRoadmapService(
            LearningRoadmapRepository roadmaps,
            RoadmapMilestoneRepository milestones,
            LearningResourceRepository resources,
            SkillRepository skills,
            StudentProfileService profiles,
            CareerRoleRepository careerRoles,
            SkillGapService skillGaps) {
        this.roadmaps = roadmaps;
        this.milestones = milestones;
        this.resources = resources;
        this.skills = skills;
        this.profiles = profiles;
        this.careerRoles = careerRoles;
        this.skillGaps = skillGaps;
    }

    @Transactional
    public List<LearningRoadmapResponse> getMyRoadmaps(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return roadmaps.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LearningRoadmapResponse generate(String email, String accountName, Long roleId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        CareerRole role = careerRoles.findById(roleId)
                .filter(careerRole -> Boolean.TRUE.equals(careerRole.getActive()))
                .orElseThrow(() -> new SkillSyncException("Career role was not found.", HttpStatus.NOT_FOUND));
        SkillGapAnalysisResponse analysis = skillGaps.analyze(email, accountName, roleId);
        List<SkillGapItemResponse> requiredWork = new ArrayList<>();
        requiredWork.addAll(analysis.missingSkills());
        requiredWork.addAll(analysis.skillsToImprove());

        LearningRoadmap roadmap = new LearningRoadmap();
        roadmap.setStudent(student);
        roadmap.setCareerRole(role);
        roadmap.setTitle(role.getName() + " preparation roadmap");
        roadmap.setDescription("Prioritized learning steps based on the latest skill gap analysis.");
        roadmap.setStatus(requiredWork.isEmpty() ? "COMPLETED" : "ACTIVE");
        roadmap = roadmaps.save(roadmap);

        List<RoadmapMilestone> roadmapMilestones = new ArrayList<>();
        for (int index = 0; index < requiredWork.size(); index++) {
            SkillGapItemResponse gap = requiredWork.get(index);
            RoadmapMilestone milestone = new RoadmapMilestone();
            milestone.setRoadmap(roadmap);
            milestone.setSkill(findSkill(gap.skillId()));
            milestone.setTitle("Develop " + gap.skillName() + " to " + gap.requiredLevel().name().toLowerCase());
            milestone.setSequenceNumber(index + 1);
            int currentRank = gap.currentLevel() == null ? 0 : gap.currentLevel().rank();
            milestone.setTargetWeeks(Math.max(1, gap.requiredLevel().rank() - currentRank));
            milestone.setCompletionStatus("PENDING");
            roadmapMilestones.add(milestone);
        }
        milestones.saveAll(roadmapMilestones);
        return toResponse(roadmap);
    }

    @Transactional
    public LearningRoadmapResponse updateMilestone(
            String email, String accountName, Long roadmapId, Long milestoneId, boolean completed) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        LearningRoadmap roadmap = roadmaps.findById(roadmapId)
                .filter(value -> value.getStudent().getId().equals(student.getId()))
                .orElseThrow(() -> new SkillSyncException("Learning roadmap was not found.", HttpStatus.NOT_FOUND));
        RoadmapMilestone milestone = milestones.findById(milestoneId)
                .filter(value -> value.getRoadmap().getId().equals(roadmapId))
                .orElseThrow(() -> new SkillSyncException("Roadmap milestone was not found.", HttpStatus.NOT_FOUND));

        milestone.setCompletionStatus(completed ? "COMPLETED" : "PENDING");
        milestone.setCompletedAt(completed ? LocalDateTime.now() : null);
        milestones.save(milestone);
        boolean allComplete = milestones.findByRoadmapIdOrderBySequenceNumberAsc(roadmapId).stream()
                .allMatch(value -> "COMPLETED".equals(value.getCompletionStatus()));
        roadmap.setStatus(allComplete ? "COMPLETED" : "ACTIVE");
        roadmaps.save(roadmap);
        return toResponse(roadmap);
    }

    private LearningRoadmapResponse toResponse(LearningRoadmap roadmap) {
        List<RoadmapMilestoneResponse> milestoneResponses = milestones
                .findByRoadmapIdOrderBySequenceNumberAsc(roadmap.getId())
                .stream()
                .map(milestone -> {
                    List<LearningResourceResponse> recommendedResources = milestone.getSkill() == null
                            ? List.of()
                            : resources.findBySkillIdAndActiveTrueOrderByTitleAsc(milestone.getSkill().getId())
                                    .stream()
                                    .map(resource -> new LearningResourceResponse(
                                            resource.getId(),
                                            resource.getTitle(),
                                            resource.getProvider(),
                                            resource.getUrl(),
                                            resource.getResourceType(),
                                            resource.getDifficulty(),
                                            resource.getDurationMinutes()))
                                    .toList();
                    return new RoadmapMilestoneResponse(
                            milestone.getId(),
                            milestone.getSkill() == null ? null : milestone.getSkill().getId(),
                            milestone.getSkill() == null ? null : milestone.getSkill().getName(),
                            milestone.getTitle(),
                            milestone.getSequenceNumber(),
                            milestone.getTargetWeeks(),
                            milestone.getCompletionStatus(),
                            milestone.getCompletedAt(),
                            recommendedResources);
                })
                .toList();
        return new LearningRoadmapResponse(
                roadmap.getId(),
                roadmap.getCareerRole() == null ? null : roadmap.getCareerRole().getId(),
                roadmap.getCareerRole() == null ? null : roadmap.getCareerRole().getName(),
                roadmap.getTitle(),
                roadmap.getDescription(),
                roadmap.getStatus(),
                roadmap.getCreatedAt(),
                milestoneResponses);
    }

    private Skill findSkill(Long skillId) {
        return skills.findById(skillId)
                .orElseThrow(() -> new SkillSyncException("Skill was not found.", HttpStatus.NOT_FOUND));
    }
}
