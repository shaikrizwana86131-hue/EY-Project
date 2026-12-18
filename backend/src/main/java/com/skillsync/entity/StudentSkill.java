package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_skills",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "skill_id"}))
@Getter
@Setter
public class StudentSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;
    @Column(name = "current_level", nullable = false)
    private Integer currentLevel = 0;
    @Column(name = "self_reported_level")
    private Integer selfReportedLevel;
    @Column(name = "assessed_level")
    private Integer assessedLevel;
    @Column(name = "assessment_count", nullable = false)
    private Integer assessmentCount = 0;
    @Column(name = "last_assessed_at")
    private LocalDateTime lastAssessedAt;
}
