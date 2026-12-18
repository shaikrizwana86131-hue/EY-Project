package com.skillsync.repository;

import com.skillsync.entity.LearningRoadmap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningRoadmapRepository extends JpaRepository<LearningRoadmap, Long> {
    List<LearningRoadmap> findByStudentId(Long studentId);
    List<LearningRoadmap> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
