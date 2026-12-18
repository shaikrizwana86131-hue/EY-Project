package com.skillsync.service;

import com.skillsync.dto.skill.SkillGapStatus;
import com.skillsync.entity.*;
import com.skillsync.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillGapServiceTest {
    @Mock CareerRoleRepository careerRoles;
    @Mock RoleSkillRequirementRepository requirements;
    @Mock StudentSkillRepository studentSkills;
    @Mock LearningResourceRepository resources;
    @Mock SkillGapSnapshotRepository snapshots;
    @Mock SkillGapSnapshotItemRepository snapshotItems;
    @Mock StudentProfileService profiles;

    private SkillGapService service;
    private Student student;
    private CareerRole role;
    private Skill java;
    private Skill sql;

    @BeforeEach
    void setUp() {
        service = new SkillGapService(
                careerRoles, requirements, studentSkills, resources, snapshots, snapshotItems, profiles);
        student = new Student();
        student.setId(7L);
        student.setEmail("student@campus.edu");
        student.setFullName("Student");
        role = new CareerRole();
        role.setId(3L);
        role.setName("Java Developer");
        role.setActive(true);
        java = skill(1L, "Java");
        sql = skill(2L, "SQL");
    }

    @Test
    void classifiesMissingWeakAndMetSkillsAndCalculatesWeightedCoverage() {
        Skill dataStructures = skill(4L, "Data Structures");
        when(profiles.findOrCreateStudent("student@campus.edu", "Student")).thenReturn(student);
        when(careerRoles.findById(3L)).thenReturn(Optional.of(role));
        when(requirements.findByCareerRoleId(3L)).thenReturn(List.of(
                requirement(java, 3, true),
                requirement(sql, 2, false),
                requirement(dataStructures, 1, true)));
        StudentSkill javaSkill = new StudentSkill();
        javaSkill.setSkill(java);
        javaSkill.setCurrentLevel(2);
        StudentSkill masteredSkill = new StudentSkill();
        masteredSkill.setSkill(dataStructures);
        masteredSkill.setCurrentLevel(1);
        when(studentSkills.findByStudentId(7L)).thenReturn(List.of(javaSkill, masteredSkill));
        when(resources.findBySkillIdAndActiveTrueOrderByTitleAsc(any())).thenReturn(List.of());
        when(snapshots.save(any(SkillGapSnapshot.class))).thenAnswer(invocation -> {
            SkillGapSnapshot snapshot = invocation.getArgument(0);
            snapshot.setId(11L);
            snapshot.setCreatedAt(LocalDateTime.now());
            return snapshot;
        });

        var result = service.analyze("student@campus.edu", "Student", 3L);

        assertEquals(new BigDecimal("66.67"), result.coverageScore());
        assertEquals(new BigDecimal("33.33"), result.gapPercent());
        assertEquals(1, result.missingSkills().size());
        assertEquals("SQL", result.missingSkills().getFirst().skillName());
        assertEquals(SkillGapStatus.NEEDS_IMPROVEMENT, result.skillsToImprove().getFirst().status());
        assertEquals(SkillGapStatus.MEETS_REQUIREMENT, result.skillsMeetingRequirement().getFirst().status());
        assertEquals(2, result.skillsToImprove().getFirst().priority());
        verify(snapshotItems).saveAll(any());
    }

    private Skill skill(Long id, String name) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setName(name);
        skill.setCategory("Programming");
        skill.setActive(true);
        return skill;
    }

    private RoleSkillRequirement requirement(Skill skill, int required, boolean core) {
        RoleSkillRequirement requirement = new RoleSkillRequirement();
        requirement.setSkill(skill);
        requirement.setRequiredLevel(required);
        requirement.setCore(core);
        return requirement;
    }
}
