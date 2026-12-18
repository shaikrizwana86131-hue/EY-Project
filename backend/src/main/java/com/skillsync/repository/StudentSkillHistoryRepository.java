package com.skillsync.repository;

import com.skillsync.entity.StudentSkillHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentSkillHistoryRepository extends JpaRepository<StudentSkillHistory, Long> {
    List<StudentSkillHistory> findByStudentSkillIdOrderByRecordedAtDesc(Long studentSkillId);
    void deleteByStudentSkillId(Long studentSkillId);
}
