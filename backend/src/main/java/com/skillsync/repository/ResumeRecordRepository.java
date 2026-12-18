package com.skillsync.repository;

import com.skillsync.entity.ResumeRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRecordRepository extends JpaRepository<ResumeRecord, Long> {
    List<ResumeRecord> findByStudentIdOrderByAnalyzedAtDesc(Long studentId);

    Optional<ResumeRecord> findByIdAndStudentId(Long id, Long studentId);
}
