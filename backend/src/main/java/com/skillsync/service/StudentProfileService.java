package com.skillsync.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.dto.profile.CareerPreferenceResponse;
import com.skillsync.dto.profile.ProfileRequest;
import com.skillsync.dto.profile.ProfileResponse;
import com.skillsync.entity.CareerRole;
import com.skillsync.entity.Student;
import com.skillsync.entity.StudentCareerPreference;
import com.skillsync.entity.User;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.CareerRoleRepository;
import com.skillsync.repository.StudentCareerPreferenceRepository;
import com.skillsync.repository.StudentRepository;
import com.skillsync.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;

@Service
public class StudentProfileService {
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    private final StudentRepository students;
    private final CareerRoleRepository careerRoles;
    private final StudentCareerPreferenceRepository preferences;
    private final ObjectMapper objectMapper;
    @Autowired(required = false)
    private UserRepository users;

    public StudentProfileService(
            StudentRepository students,
            CareerRoleRepository careerRoles,
            StudentCareerPreferenceRepository preferences,
            ObjectMapper objectMapper) {
        this.students = students;
        this.careerRoles = careerRoles;
        this.preferences = preferences;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ProfileResponse getProfile(String email, String accountName) {
        Student student = findOrCreateStudent(email, accountName);
        return toResponse(student);
    }

    @Transactional
    public ProfileResponse updateProfile(String email, String accountName, ProfileRequest request) {
        Student student = findOrCreateStudent(email, accountName);
        student.setFullName(request.fullName().trim());
        student.setPhoneNumber(clean(request.phoneNumber()));
        student.setCollege(clean(request.college()));
        student.setDegree(clean(request.degree()));
        student.setDepartment(clean(request.department()));
        student.setGraduationYear(request.graduationYear());
        student.setCgpa(request.cgpa());
        student.setCareerObjective(clean(request.careerObjective()));
        student.setTechnicalInterests(encodeInterests(request.technicalInterests()));
        student.setLinkedinUrl(clean(request.linkedinUrl()));
        student.setGithubUrl(clean(request.githubUrl()));
        student.setPortfolioUrl(clean(request.portfolioUrl()));
        student.setProfilePhotoUrl(clean(request.profilePhotoUrl()));

        List<Long> roleIds = request.preferredRoleIds() == null ? List.of() : request.preferredRoleIds();
        if (new HashSet<>(roleIds).size() != roleIds.size()) {
            throw new SkillSyncException("Preferred role IDs must be unique.", HttpStatus.BAD_REQUEST);
        }

        List<CareerRole> selectedRoles = careerRoles.findAllById(roleIds).stream()
                .filter(CareerRole::getActive)
                .toList();
        if (selectedRoles.size() != roleIds.size()) {
            throw new SkillSyncException("One or more preferred career roles were not found.", HttpStatus.BAD_REQUEST);
        }

        students.save(student);
        preferences.deleteByStudentId(student.getId());
        List<StudentCareerPreference> rows = new ArrayList<>();
        for (int index = 0; index < roleIds.size(); index++) {
            Long roleId = roleIds.get(index);
            CareerRole role = selectedRoles.stream()
                    .filter(candidate -> candidate.getId().equals(roleId))
                    .findFirst()
                    .orElseThrow(() -> new SkillSyncException(
                            "One or more preferred career roles were not found.", HttpStatus.BAD_REQUEST));
            StudentCareerPreference preference = new StudentCareerPreference();
            preference.setStudent(student);
            preference.setCareerRole(role);
            preference.setPriorityOrder(index + 1);
            rows.add(preference);
            if (index == 0) {
                student.setTargetRole(role.getName());
            }
        }
        if (rows.isEmpty()) {
            student.setTargetRole(null);
        }
        preferences.saveAll(rows);
        return toResponse(student);
    }

    @Transactional
    public Student findOrCreateStudent(String email, String accountName) {
        return students.findByEmailIgnoreCase(email).orElseGet(() -> {
            Student student = new Student();
            student.setEmail(email);
            student.setFullName(accountName);
            if (users != null) {
                users.findByEmailIgnoreCase(email).ifPresent(user -> {
                    student.setFullName(user.getFullName());
                    student.setPhoneNumber(clean(user.getPhoneNumber()));
                    student.setCollege(clean(user.getCollegeName()));
                    student.setDepartment(clean(user.getDepartment()));
                    student.setGraduationYear(parseGraduationYear(user.getGraduationYear()));
                });
            }
            return students.save(student);
        });
    }

    private Integer parseGraduationYear(String value) {
        if (!present(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.matches("^\\d{4}$")) {
            int year = Integer.parseInt(trimmed);
            return (year >= 2000 && year <= 2100) ? year : null;
        }
        int currentYear = java.time.Year.now().getValue();
        return switch (trimmed.toLowerCase()) {
            case "1st year" -> currentYear + 3;
            case "2nd year" -> currentYear + 2;
            case "3rd year" -> currentYear + 1;
            case "4th year" -> currentYear;
            default -> null;
        };
    }

    private ProfileResponse toResponse(Student student) {
        List<CareerPreferenceResponse> preferredRoles = preferences
                .findByStudentIdOrderByPriorityOrderAsc(student.getId())
                .stream()
                .map(preference -> new CareerPreferenceResponse(
                        preference.getCareerRole().getId(),
                        preference.getCareerRole().getName(),
                        preference.getPriorityOrder()))
                .toList();

        int completed = 0;
        List<Predicate<Student>> fields = List.of(
                value -> present(value.getFullName()),
                value -> present(value.getEmail()),
                value -> present(value.getPhoneNumber()),
                value -> present(value.getCollege()),
                value -> present(value.getDegree()),
                value -> present(value.getDepartment()),
                value -> value.getGraduationYear() != null,
                value -> value.getCgpa() != null,
                value -> present(value.getCareerObjective()),
                value -> !decodeInterests(value.getTechnicalInterests()).isEmpty(),
                value -> present(value.getLinkedinUrl()),
                value -> present(value.getGithubUrl()),
                value -> present(value.getPortfolioUrl()),
                value -> present(value.getProfilePhotoUrl()),
                value -> !preferredRoles.isEmpty());
        for (Predicate<Student> field : fields) {
            if (field.test(student)) {
                completed++;
            }
        }
        int completionPercent = Math.round(completed * 100.0f / fields.size());

        return new ProfileResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getPhoneNumber(),
                student.getCollege(),
                student.getDegree(),
                student.getDepartment(),
                student.getGraduationYear(),
                student.getCgpa(),
                student.getCareerObjective(),
                decodeInterests(student.getTechnicalInterests()),
                student.getLinkedinUrl(),
                student.getGithubUrl(),
                student.getPortfolioUrl(),
                student.getProfilePhotoUrl(),
                preferredRoles,
                completionPercent);
    }

    private String encodeInterests(List<String> interests) {
        if (interests == null || interests.isEmpty()) {
            return null;
        }
        List<String> cleaned = interests.stream()
                .map(String::trim)
                .filter(Predicate.not(String::isEmpty))
                .distinct()
                .toList();
        try {
            return objectMapper.writeValueAsString(cleaned);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not encode technical interests.", exception);
        }
    }

    private List<String> decodeInterests(String interests) {
        if (!present(interests)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(interests, STRING_LIST);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored technical interests could not be decoded.", exception);
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean present(String value) {
        return value != null && !value.isBlank();
    }
}
