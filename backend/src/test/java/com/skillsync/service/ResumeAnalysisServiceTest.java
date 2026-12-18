package com.skillsync.service;

import com.skillsync.dto.resume.ResumeAnalysisRequest;
import com.skillsync.dto.resume.ResumeAnalysisResponse;
import com.skillsync.entity.CareerRole;
import com.skillsync.entity.RoleSkillRequirement;
import com.skillsync.entity.Skill;
import com.skillsync.repository.CareerRoleRepository;
import com.skillsync.repository.RoleSkillRequirementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumeAnalysisServiceTest {
    @Mock
    private CareerRoleRepository careerRoles;
    @Mock
    private RoleSkillRequirementRepository requirements;
    @InjectMocks
    private ResumeAnalysisService service;

    @Test
    void matchesWholeSkillNamesInsteadOfSubstringMatches() {
        CareerRole role = new CareerRole();
        role.setId(5L);
        role.setName("Backend Developer");
        role.setActive(true);

        Skill java = skill(1L, "Java");
        Skill javascript = skill(2L, "JavaScript");
        RoleSkillRequirement javaRequirement = requirement(java, 3, true);
        RoleSkillRequirement javascriptRequirement = requirement(javascript, 2, false);

        when(careerRoles.findById(5L)).thenReturn(Optional.of(role));
        when(requirements.findByCareerRoleId(5L)).thenReturn(List.of(javaRequirement, javascriptRequirement));

        ResumeAnalysisResponse response = service.analyze(
                new ResumeAnalysisRequest(5L, "Built client applications with JavaScript."));

        assertEquals(33.33, response.skillKeywordCoveragePercent().doubleValue());
        assertEquals(List.of("JavaScript"), response.matchedSkills().stream()
                .map(item -> item.skillName()).toList());
        assertEquals(List.of("Java"), response.missingSkills().stream()
                .map(item -> item.skillName()).toList());
        org.junit.jupiter.api.Assertions.assertTrue(
                response.disclaimer().contains("may be stored"));
    }

    private Skill skill(Long id, String name) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setName(name);
        skill.setCategory("Programming");
        skill.setActive(true);
        return skill;
    }

    private RoleSkillRequirement requirement(Skill skill, int level, boolean core) {
        RoleSkillRequirement requirement = new RoleSkillRequirement();
        requirement.setSkill(skill);
        requirement.setRequiredLevel(level);
        requirement.setCore(core);
        return requirement;
    }
}
