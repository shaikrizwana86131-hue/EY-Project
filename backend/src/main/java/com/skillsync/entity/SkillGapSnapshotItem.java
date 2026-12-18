package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "skill_gap_snapshot_items")
@Getter
@Setter
public class SkillGapSnapshotItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "snapshot_id", nullable = false)
    private SkillGapSnapshot snapshot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(name = "required_level", nullable = false)
    private Integer requiredLevel;

    @Column(name = "current_level", nullable = false)
    private Integer currentLevel;

    @Column(name = "gap_status", nullable = false, length = 20)
    private String gapStatus;

    @Column(name = "priority_order", nullable = false)
    private Integer priorityOrder;
}
