package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "role_skill_requirements",
       uniqueConstraints = @UniqueConstraint(columnNames = {"career_role_id", "skill_id"}))
@Getter
@Setter
public class RoleSkillRequirement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "career_role_id", nullable = false)
    private CareerRole careerRole;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;
    @Column(name = "required_level", nullable = false)
    private Integer requiredLevel;
    @Column(name = "is_core", nullable = false)
    private Boolean core = true;
}
