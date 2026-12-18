package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_skill_history")
@Getter
@Setter
public class StudentSkillHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_skill_id", nullable = false)
    private StudentSkill studentSkill;

    @Column(name = "previous_level")
    private Integer previousLevel;

    @Column(name = "new_level", nullable = false)
    private Integer newLevel;

    @Column(name = "level_source", nullable = false, length = 30)
    private String levelSource;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    @PrePersist
    public void prePersist() {
        if (recordedAt == null) {
            recordedAt = LocalDateTime.now();
        }
    }
}
