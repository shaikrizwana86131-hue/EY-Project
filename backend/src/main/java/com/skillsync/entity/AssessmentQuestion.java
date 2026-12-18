package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "assessment_questions")
@Getter
@Setter
public class AssessmentQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String prompt;
    @Column(name = "option_a", nullable = false, length = 500)
    private String optionA;
    @Column(name = "option_b", nullable = false, length = 500)
    private String optionB;
    @Column(name = "option_c", nullable = false, length = 500)
    private String optionC;
    @Column(name = "option_d", nullable = false, length = 500)
    private String optionD;
    @Column(name = "correct_option", nullable = false, length = 1)
    private String correctOption;
    @Column(columnDefinition = "TEXT")
    private String explanation;
}
