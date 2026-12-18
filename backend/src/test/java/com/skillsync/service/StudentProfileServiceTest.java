package com.skillsync.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.dto.profile.ProfileRequest;
import com.skillsync.entity.CareerRole;
import com.skillsync.entity.Student;
import com.skillsync.entity.StudentCareerPreference;
import com.skillsync.repository.CareerRoleRepository;
import com.skillsync.repository.StudentCareerPreferenceRepository;
import com.skillsync.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileServiceTest {
    @Mock StudentRepository students;
    @Mock CareerRoleRepository careerRoles;
    @Mock StudentCareerPreferenceRepository preferences;

    private StudentProfileService service;
    private Student student;

    @BeforeEach
    void setUp() {
        service = new StudentProfileService(students, careerRoles, preferences, new ObjectMapper());
        student = new Student();
        student.setId(5L);
        student.setEmail("student@campus.edu");
        student.setFullName("Student Name");
    }

    @Test
    void returnsCompletionBasedOnPersistedProfileFields() {
        when(students.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(student));
        when(preferences.findByStudentIdOrderByPriorityOrderAsc(5L)).thenReturn(List.of());

        var response = service.getProfile("student@campus.edu", "Account Name");

        assertEquals(13, response.profileCompletionPercent());
        assertTrue(response.technicalInterests().isEmpty());
        assertEquals("student@campus.edu", response.email());
    }

    @Test
    void updatesProfileAndOrderedCareerPreferences() {
        CareerRole role = new CareerRole();
        role.setId(8L);
        role.setName("Java Developer");
        role.setActive(true);
        when(students.findByEmailIgnoreCase("student@campus.edu")).thenReturn(Optional.of(student));
        when(careerRoles.findAllById(List.of(8L))).thenReturn(List.of(role));
        when(students.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(preferences.findByStudentIdOrderByPriorityOrderAsc(5L)).thenAnswer(invocation -> {
            StudentCareerPreference preference = new StudentCareerPreference();
            preference.setStudent(student);
            preference.setCareerRole(role);
            preference.setPriorityOrder(1);
            return List.of(preference);
        });

        ProfileRequest request = new ProfileRequest(
                "Updated Name",
                "+1-555-555-0100",
                "Example College",
                "BSc",
                "Computer Science",
                2027,
                null,
                null,
                List.of("Java", "Databases"),
                null,
                null,
                null,
                null,
                List.of(8L));
        var response = service.updateProfile("student@campus.edu", "Account Name", request);

        assertEquals("Updated Name", response.fullName());
        assertEquals(List.of("Java", "Databases"), response.technicalInterests());
        assertEquals("Java Developer", response.preferredRoles().getFirst().roleName());
        verify(preferences).deleteByStudentId(5L);
        verify(preferences).saveAll(argThat(values -> ((List<?>) values).size() == 1));
    }
}
