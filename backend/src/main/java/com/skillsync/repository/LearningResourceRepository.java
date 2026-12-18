package com.skillsync.repository;

import com.skillsync.entity.LearningResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningResourceRepository extends JpaRepository<LearningResource, Long> {
    java.util.List<LearningResource> findBySkillIdAndActiveTrueOrderByTitleAsc(Long skillId);
    java.util.List<LearningResource> findByActiveTrueOrderByTitleAsc();
    List<LearningResource> findByActiveTrue();
}
