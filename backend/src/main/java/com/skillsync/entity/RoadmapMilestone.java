package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "roadmap_milestones")
@Getter
@Setter
public class RoadmapMilestone {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roadmap_id", nullable = false)
    private LearningRoadmap roadmap;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;
    @Column(name = "target_weeks")
    private Integer targetWeeks;
    @Column(name = "completion_status", nullable = false, length = 40)
    private String completionStatus = "PENDING";
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
