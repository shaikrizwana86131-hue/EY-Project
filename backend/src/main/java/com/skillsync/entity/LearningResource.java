package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "learning_resources")
@Getter
@Setter
public class LearningResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(length = 120)
    private String provider;
    @Column(nullable = false, length = 1000)
    private String url;
    @Column(name = "resource_type", length = 50)
    private String resourceType;
    @Column(length = 40)
    private String difficulty;
    @Column(name = "duration_minutes")
    private Integer durationMinutes;
    @Column(nullable = false)
    private Boolean active = true;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "skill_id")
    private Skill skill;
}
