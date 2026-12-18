package com.skillsync.repository;

import com.skillsync.entity.SkillGapSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkillGapSnapshotRepository extends JpaRepository<SkillGapSnapshot, Long> {
    List<SkillGapSnapshot> findTop20ByStudentIdAndCareerRoleIdOrderByCreatedAtDesc(Long studentId, Long careerRoleId);
}
