package com.skillsync.repository;

import com.skillsync.entity.StudentCareerPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentCareerPreferenceRepository extends JpaRepository<StudentCareerPreference, Long> {
    List<StudentCareerPreference> findByStudentIdOrderByPriorityOrderAsc(Long studentId);
    void deleteByStudentId(Long studentId);
}
