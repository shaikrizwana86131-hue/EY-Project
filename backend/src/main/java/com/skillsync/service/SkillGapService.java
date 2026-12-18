package com.skillsync.service;

import com.skillsync.dto.learning.LearningResourceResponse;
import com.skillsync.dto.skill.*;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SkillGapService {
    private final CareerRoleRepository careerRoles;
    private final RoleSkillRequirementRepository requirements;
    private final StudentSkillRepository studentSkills;
    private final LearningResourceRepository resources;
    private final SkillGapSnapshotRepository snapshots;
    private final SkillGapSnapshotItemRepository snapshotItems;
    private final StudentProfileService profiles;

    public SkillGapService(
            CareerRoleRepository careerRoles,
            RoleSkillRequirementRepository requirements,
            StudentSkillRepository studentSkills,
            LearningResourceRepository resources,
            SkillGapSnapshotRepository snapshots,
            SkillGapSnapshotItemRepository snapshotItems,
            StudentProfileService profiles) {
        this.careerRoles = careerRoles;
        this.requirements = requirements;
        this.studentSkills = studentSkills;
        this.resources = resources;
        this.snapshots = snapshots;
        this.snapshotItems = snapshotItems;
        this.profiles = profiles;
    }

    @Transactional
    public SkillGapAnalysisResponse analyze(String email, String accountName, Long roleId) {
        return calculate(email, accountName, roleId, true);
    }

    @Transactional
    public SkillGapAnalysisResponse preview(String email, String accountName, Long roleId) {
        return calculate(email, accountName, roleId, false);
    }

    private SkillGapAnalysisResponse calculate(String email, String accountName, Long roleId, boolean recordHistory) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        CareerRole role = careerRoles.findById(roleId)
                .filter(careerRole -> Boolean.TRUE.equals(careerRole.getActive()))
                .orElseThrow(() -> new SkillSyncException("Career role was not found.", HttpStatus.NOT_FOUND));
        List<RoleSkillRequirement> roleRequirements = requirements.findByCareerRoleId(roleId);
        if (roleRequirements.isEmpty()) {
            throw new SkillSyncException(
                    "This career role has no configured skill requirements.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Map<Long, Integer> currentLevels = new HashMap<>();
        for (StudentSkill studentSkill : studentSkills.findByStudentId(student.getId())) {
            currentLevels.put(studentSkill.getSkill().getId(), studentSkill.getCurrentLevel());
        }

        int totalWeight = 0;
        double earnedWeight = 0;
        List<GapRow> rows = new ArrayList<>();
        for (RoleSkillRequirement requirement : roleRequirements) {
            int requiredLevel = requirement.getRequiredLevel();
            int currentLevel = currentLevels.getOrDefault(requirement.getSkill().getId(), 0);
            int weight = Boolean.TRUE.equals(requirement.getCore()) ? 2 : 1;
            totalWeight += weight;
            earnedWeight += weight * Math.min(currentLevel, requiredLevel) / (double) requiredLevel;

            SkillGapStatus status = currentLevel == 0
                    ? SkillGapStatus.MISSING
                    : currentLevel < requiredLevel ? SkillGapStatus.NEEDS_IMPROVEMENT : SkillGapStatus.MEETS_REQUIREMENT;
            rows.add(new GapRow(requirement, currentLevel, status, priority(status, weight == 2)));
        }
        rows.sort(Comparator.comparingInt(GapRow::priority)
                .thenComparing(row -> row.requirement().getSkill().getName(), String.CASE_INSENSITIVE_ORDER));

        BigDecimal coverage = BigDecimal.valueOf(earnedWeight * 100.0 / totalWeight)
                .setScale(2, RoundingMode.HALF_UP);
        Long snapshotId = null;
        LocalDateTime analyzedAt = LocalDateTime.now();
        if (recordHistory) {
            SkillGapSnapshot snapshot = new SkillGapSnapshot();
            snapshot.setStudent(student);
            snapshot.setCareerRole(role);
            snapshot.setCoverageScore(coverage);
            SkillGapSnapshot savedSnapshot = snapshots.save(snapshot);
            List<SkillGapSnapshotItem> savedItems = rows.stream().map(row -> {
                SkillGapSnapshotItem item = new SkillGapSnapshotItem();
                item.setSnapshot(savedSnapshot);
                item.setSkill(row.requirement().getSkill());
                item.setRequiredLevel(row.requirement().getRequiredLevel());
                item.setCurrentLevel(row.currentLevel());
                item.setGapStatus(row.status().name());
                item.setPriorityOrder(row.priority());
                return item;
            }).toList();
            snapshotItems.saveAll(savedItems);
            snapshotId = savedSnapshot.getId();
            analyzedAt = savedSnapshot.getCreatedAt();
        }

        List<SkillGapItemResponse> items = rows.stream().map(this::toResponse).toList();
        return new SkillGapAnalysisResponse(
                snapshotId,
                role.getId(),
                role.getName(),
                coverage,
                BigDecimal.valueOf(100).subtract(coverage).setScale(2, RoundingMode.HALF_UP),
                analyzedAt,
                filter(items, SkillGapStatus.MISSING),
                filter(items, SkillGapStatus.NEEDS_IMPROVEMENT),
                filter(items, SkillGapStatus.MEETS_REQUIREMENT));
    }

    @Transactional
    public List<SkillGapHistoryResponse> history(String email, String accountName, Long roleId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        List<SkillGapSnapshot> history = snapshots
                .findTop20ByStudentIdAndCareerRoleIdOrderByCreatedAtDesc(student.getId(), roleId);
        List<SkillGapHistoryResponse> result = new ArrayList<>();
        for (int index = 0; index < history.size(); index++) {
            SkillGapSnapshot current = history.get(index);
            BigDecimal change = index + 1 < history.size()
                    ? current.getCoverageScore().subtract(history.get(index + 1).getCoverageScore())
                    : null;
            result.add(new SkillGapHistoryResponse(
                    current.getId(), current.getCoverageScore(), change, current.getCreatedAt()));
        }
        return result;
    }

    private SkillGapItemResponse toResponse(GapRow row) {
        Skill skill = row.requirement().getSkill();
        ProficiencyLevel current = ProficiencyLevel.fromRank(row.currentLevel());
        ProficiencyLevel required = ProficiencyLevel.fromRank(row.requirement().getRequiredLevel());
        List<LearningResourceResponse> recommendations = resources
                .findBySkillIdAndActiveTrueOrderByTitleAsc(skill.getId())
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

        String recommendation = switch (row.status()) {
            case MISSING -> "Start learning " + skill.getName() + " at the " + required.name().toLowerCase() + " level.";
            case NEEDS_IMPROVEMENT -> "Improve " + skill.getName() + " from "
                    + current.name().toLowerCase() + " to " + required.name().toLowerCase() + ".";
            case MEETS_REQUIREMENT -> "Maintain " + skill.getName() + " proficiency through continued practice.";
        };
        return new SkillGapItemResponse(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                current,
                required,
                row.status(),
                Boolean.TRUE.equals(row.requirement().getCore()),
                row.priority(),
                recommendation,
                recommendations);
    }

    private List<SkillGapItemResponse> filter(List<SkillGapItemResponse> items, SkillGapStatus status) {
        return items.stream().filter(item -> item.status() == status).toList();
    }

    private int priority(SkillGapStatus status, boolean core) {
        return switch (status) {
            case MISSING -> core ? 1 : 3;
            case NEEDS_IMPROVEMENT -> core ? 2 : 4;
            case MEETS_REQUIREMENT -> 5;
        };
    }

    private record GapRow(
            RoleSkillRequirement requirement,
            int currentLevel,
            SkillGapStatus status,
            int priority) {
    }
}
