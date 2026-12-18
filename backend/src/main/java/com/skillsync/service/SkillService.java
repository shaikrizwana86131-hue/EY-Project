package com.skillsync.service;

import com.skillsync.dto.skill.*;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SkillService {
    private final SkillRepository skills;
    private final StudentSkillRepository studentSkills;
    private final StudentSkillHistoryRepository history;
    private final StudentProfileService profiles;

    public SkillService(
            SkillRepository skills,
            StudentSkillRepository studentSkills,
            StudentSkillHistoryRepository history,
            StudentProfileService profiles) {
        this.skills = skills;
        this.studentSkills = studentSkills;
        this.history = history;
        this.profiles = profiles;
    }

    @Transactional
    public List<SkillResponse> searchCatalog(String search, String category) {
        return skills.searchActive(blankToNull(search), blankToNull(category)).stream()
                .map(this::toSkillResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentSkillResponse> getStudentSkills(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return studentSkills.findByStudentIdOrderById(student.getId()).stream()
                .map(this::toStudentSkillResponse)
                .toList();
    }

    @Transactional
    public StudentSkillResponse updateStudentSkill(
            String email, String accountName, Long skillId, StudentSkillRequest request) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        Skill skill = findActiveSkill(skillId);
        StudentSkill entry = studentSkills.findByStudentIdAndSkillId(student.getId(), skillId)
                .orElseGet(() -> {
                    StudentSkill created = new StudentSkill();
                    created.setStudent(student);
                    created.setSkill(skill);
                    created.setAssessmentCount(0);
                    created.setCurrentLevel(0);
                    return created;
                });

        Integer previousLevel = entry.getSelfReportedLevel();
        entry.setSelfReportedLevel(request.selfReportedLevel().rank());
        int effectiveLevel = entry.getAssessedLevel() == null
                ? request.selfReportedLevel().rank()
                : entry.getAssessedLevel();
        entry.setCurrentLevel(effectiveLevel);
        entry = studentSkills.save(entry);
        recordHistory(entry, previousLevel, request.selfReportedLevel().rank(), "SELF_REPORTED");
        return toStudentSkillResponse(entry);
    }

    @Transactional
    public void removeStudentSkill(String email, String accountName, Long skillId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        StudentSkill entry = studentSkills.findByStudentIdAndSkillId(student.getId(), skillId)
                .orElseThrow(() -> new SkillSyncException("Student skill was not found.", HttpStatus.NOT_FOUND));
        history.deleteByStudentSkillId(entry.getId());
        studentSkills.delete(entry);
    }

    @Transactional
    public List<SkillHistoryResponse> getSkillHistory(String email, String accountName, Long skillId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        StudentSkill entry = studentSkills.findByStudentIdAndSkillId(student.getId(), skillId)
                .orElseThrow(() -> new SkillSyncException("Student skill was not found.", HttpStatus.NOT_FOUND));
        return history.findByStudentSkillIdOrderByRecordedAtDesc(entry.getId()).stream()
                .map(item -> new SkillHistoryResponse(
                        ProficiencyLevel.fromRank(item.getPreviousLevel()),
                        ProficiencyLevel.fromRank(item.getNewLevel()),
                        item.getLevelSource(),
                        item.getRecordedAt()))
                .toList();
    }

    @Transactional
    public void recordAssessment(Student student, Skill skill, int scorePercent) {
        StudentSkill entry = studentSkills.findByStudentIdAndSkillId(student.getId(), skill.getId())
                .orElseGet(() -> {
                    StudentSkill created = new StudentSkill();
                    created.setStudent(student);
                    created.setSkill(skill);
                    created.setCurrentLevel(0);
                    created.setAssessmentCount(0);
                    return created;
                });
        Integer previousLevel = entry.getAssessedLevel();
        int assessedLevel = ProficiencyLevel.fromAssessmentPercent(scorePercent).rank();
        entry.setAssessedLevel(assessedLevel);
        entry.setCurrentLevel(assessedLevel);
        entry.setAssessmentCount(entry.getAssessmentCount() + 1);
        entry.setLastAssessedAt(LocalDateTime.now());
        studentSkills.save(entry);
        recordHistory(entry, previousLevel, assessedLevel, "ASSESSMENT");
    }

    @Transactional
    public SkillResponse createSkill(SkillRequest request) {
        Skill skill = new Skill();
        skill.setName(request.name().trim());
        skill.setCategory(request.category().trim());
        skill.setDescription(blankToNull(request.description()));
        skill.setActive(true);
        return toSkillResponse(skills.save(skill));
    }

    @Transactional
    public SkillResponse updateSkill(Long skillId, SkillRequest request) {
        Skill skill = findActiveSkill(skillId);
        skill.setName(request.name().trim());
        skill.setCategory(request.category().trim());
        skill.setDescription(blankToNull(request.description()));
        return toSkillResponse(skills.save(skill));
    }

    @Transactional
    public void deactivateSkill(Long skillId) {
        Skill skill = skills.findById(skillId)
                .orElseThrow(() -> new SkillSyncException("Skill was not found.", HttpStatus.NOT_FOUND));
        skill.setActive(false);
        skills.save(skill);
    }

    private Skill findActiveSkill(Long skillId) {
        Skill skill = skills.findById(skillId)
                .orElseThrow(() -> new SkillSyncException("Skill was not found.", HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(skill.getActive())) {
            throw new SkillSyncException("Skill is not active.", HttpStatus.NOT_FOUND);
        }
        return skill;
    }

    private void recordHistory(StudentSkill entry, Integer previousLevel, int newLevel, String source) {
        if (previousLevel != null && previousLevel == newLevel) {
            return;
        }
        StudentSkillHistory record = new StudentSkillHistory();
        record.setStudentSkill(entry);
        record.setPreviousLevel(previousLevel);
        record.setNewLevel(newLevel);
        record.setLevelSource(source);
        history.save(record);
    }

    private SkillResponse toSkillResponse(Skill skill) {
        return new SkillResponse(skill.getId(), skill.getName(), skill.getCategory(), skill.getDescription());
    }

    private StudentSkillResponse toStudentSkillResponse(StudentSkill entry) {
        return new StudentSkillResponse(
                entry.getSkill().getId(),
                entry.getSkill().getName(),
                entry.getSkill().getCategory(),
                ProficiencyLevel.fromRank(entry.getSelfReportedLevel()),
                ProficiencyLevel.fromRank(entry.getAssessedLevel()),
                ProficiencyLevel.fromRank(entry.getCurrentLevel()),
                entry.getLastAssessedAt());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
