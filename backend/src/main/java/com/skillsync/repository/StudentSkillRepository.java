package com.skillsync.repository;

import com.skillsync.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudentId(Long studentId);
    List<StudentSkill> findByStudentIdOrderById(Long studentId);
    Optional<StudentSkill> findByStudentIdAndSkillId(Long studentId, Long skillId);
    void deleteByStudentIdAndSkillId(Long studentId, Long skillId);
}
