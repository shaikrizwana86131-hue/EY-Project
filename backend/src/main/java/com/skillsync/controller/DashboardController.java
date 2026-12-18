package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.dashboard.AdminDashboardResponse;
import com.skillsync.dto.dashboard.AdminStudentResponse;
import com.skillsync.dto.dashboard.StudentDashboardResponse;
import com.skillsync.entity.Student;
import com.skillsync.repository.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.StudentProfileService;
import com.skillsync.service.StudentProgressService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final StudentProfileService profiles;
    private final StudentProgressService progress;
    private final StudentRepository students;
    private final SkillRepository skills;
    private final CareerRoleRepository careerRoles;
    private final AssessmentRepository assessments;
    private final LearningResourceRepository resources;
    private final CodingPracticeAttemptRepository codingAttempts;
    private final InterviewPracticeSessionRepository interviewSessions;

    public DashboardController(
            StudentProfileService profiles,
            StudentProgressService progress,
            StudentRepository students,
            SkillRepository skills,
            CareerRoleRepository careerRoles,
            AssessmentRepository assessments,
            LearningResourceRepository resources,
            CodingPracticeAttemptRepository codingAttempts,
            InterviewPracticeSessionRepository interviewSessions) {
        this.profiles = profiles;
        this.progress = progress;
        this.students = students;
        this.skills = skills;
        this.careerRoles = careerRoles;
        this.assessments = assessments;
        this.resources = resources;
        this.codingAttempts = codingAttempts;
        this.interviewSessions = interviewSessions;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<StudentDashboardResponse>> studentDashboard(
            @AuthenticationPrincipal AuthenticatedUser account) {
        String email = account.getUsername();
        String name = account.getUser().getFullName();
        StudentDashboardResponse response = new StudentDashboardResponse(
                profiles.getProfile(email, name),
                progress.getProgress(email, name),
                progress.getReadiness(email, name));
        return ResponseEntity.ok(ApiResponse.success("Student dashboard.", response));
    }

    @GetMapping("/dashboard/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> adminDashboard() {
        AdminDashboardResponse response = new AdminDashboardResponse(
                students.count(), skills.count(), careerRoles.count(), assessments.count(),
                resources.count(), codingAttempts.count(), interviewSessions.count());
        return ResponseEntity.ok(ApiResponse.success("Admin dashboard.", response));
    }

    @GetMapping("/admin/students")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<AdminStudentResponse>>> students(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<AdminStudentResponse> result = studentsPage(search, pageable);
        return ResponseEntity.ok(ApiResponse.success("Student management list.", result));
    }

    private Page<AdminStudentResponse> studentsPage(String search, Pageable pageable) {
        String query = search == null ? "" : search.trim();
        Page<Student> page = query.isEmpty()
                ? students.findAll(pageable)
                : students.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        query, query, pageable);
        return page.map(student -> new AdminStudentResponse(
                student.getId(), student.getFullName(), student.getEmail(), student.getCollege(),
                student.getDepartment(), student.getGraduationYear(), student.getTargetRole(),
                student.getCreatedAt()));
    }
}
