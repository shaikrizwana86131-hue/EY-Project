package com.skillsync.repository;

import com.skillsync.entity.RoleSkillRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoleSkillRequirementRepository extends JpaRepository<RoleSkillRequirement, Long> {
    List<RoleSkillRequirement> findByCareerRoleId(Long careerRoleId);
    void deleteByCareerRoleId(Long careerRoleId);
}
