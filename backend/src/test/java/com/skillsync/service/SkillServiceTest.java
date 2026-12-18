package com.skillsync.service;

import com.skillsync.dto.skill.ProficiencyLevel;
import com.skillsync.dto.skill.StudentSkillRequest;
import com.skillsync.entity.Skill;
import com.skillsync.entity.Student;
import com.skillsync.entity.StudentSkill;
import com.skillsync.repository.SkillRepository;
import com.skillsync.repository.StudentSkillHistoryRepository;
import com.skillsync.repository.StudentSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillServiceTest {
    @Mock SkillRepository skills;
    @Mock StudentSkillRepository studentSkills;
    @Mock StudentSkillHistoryRepository history;
    @Mock StudentProfileService profiles;

    private SkillService service;
    private Student student;
    private Skill skill;
    private StudentSkill existing;

    @BeforeEach
    void setUp() {
        service = new SkillService(skills, studentSkills, history, profiles);
        student = new Student();
        student.setId(1L);
        student.setEmail("student@campus.edu");
        student.setFullName("Student");
        skill = new Skill();
        skill.setId(2L);
        skill.setName("Java");
        skill.setCategory("Programming");
        skill.setActive(true);
        existing = new StudentSkill();
        existing.setId(3L);
        existing.setStudent(student);
        existing.setSkill(skill);
        existing.setSelfReportedLevel(ProficiencyLevel.BEGINNER.rank());
        existing.setAssessedLevel(ProficiencyLevel.ADVANCED.rank());
        existing.setCurrentLevel(ProficiencyLevel.ADVANCED.rank());
        existing.setAssessmentCount(1);
    }

    @Test
    void selfReportedAndAssessmentProficiencyRemainSeparate() {
        when(profiles.findOrCreateStudent("student@campus.edu", "Student")).thenReturn(student);
        when(skills.findById(2L)).thenReturn(Optional.of(skill));
        when(studentSkills.findByStudentIdAndSkillId(1L, 2L)).thenReturn(Optional.of(existing));
        when(studentSkills.save(any(StudentSkill.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.updateStudentSkill(
                "student@campus.edu", "Student", 2L, new StudentSkillRequest(ProficiencyLevel.EXPERT));

        assertEquals(ProficiencyLevel.EXPERT, response.selfReportedLevel());
        assertEquals(ProficiencyLevel.ADVANCED, response.assessedLevel());
        assertEquals(ProficiencyLevel.ADVANCED, response.effectiveLevel());
        ArgumentCaptor<com.skillsync.entity.StudentSkillHistory> historyCaptor =
                ArgumentCaptor.forClass(com.skillsync.entity.StudentSkillHistory.class);
        verify(history).save(historyCaptor.capture());
        assertEquals(1, historyCaptor.getValue().getPreviousLevel());
        assertEquals(4, historyCaptor.getValue().getNewLevel());
        assertEquals("SELF_REPORTED", historyCaptor.getValue().getLevelSource());
    }
}
