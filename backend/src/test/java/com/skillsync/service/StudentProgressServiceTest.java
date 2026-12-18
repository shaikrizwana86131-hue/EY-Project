package com.skillsync.service;

import com.skillsync.dto.profile.ProfileResponse;
import com.skillsync.dto.progress.PlacementReadinessResponse;
import com.skillsync.entity.Student;
import com.skillsync.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentProgressServiceTest {
    @Mock
    private StudentSkillRepository studentSkills;
    @Mock
    private AssessmentResultRepository assessmentResults;
    @Mock
    private LearningRoadmapRepository roadmaps;
    @Mock
    private RoadmapMilestoneRepository milestones;
    @Mock
    private StudentCareerPreferenceRepository preferences;
    @Mock
    private StudentProfileService profiles;
    @Mock
    private SkillGapService skillGaps;
    @InjectMocks
    private StudentProgressService service;

    @Test
    void readinessWithoutPreferredRoleDoesNotClaimSkillCoverage() {
        Student student = new Student();
        student.setId(8L);
        when(profiles.findOrCreateStudent("student@example.test", "Student")).thenReturn(student);
        when(profiles.getProfile("student@example.test", "Student")).thenReturn(
                new ProfileResponse(
                        8L, "Student", "student@example.test", null, null, null, null,
                        null, null, null, List.of(), null, null, null, null, List.of(), 80));
        when(preferences.findByStudentIdOrderByPriorityOrderAsc(8L)).thenReturn(List.of());
        when(assessmentResults.findByStudentIdOrderBySubmittedAtDesc(8L)).thenReturn(List.of());
        when(roadmaps.findByStudentId(8L)).thenReturn(List.of());

        PlacementReadinessResponse response =
                service.getReadiness("student@example.test", "Student");

        assertEquals(20.0, response.readinessScore().doubleValue());
        assertNull(response.primaryCareerRole());
        assertNull(response.skillCoverageScore());
    }
}
