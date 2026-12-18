package com.skillsync.service;

import com.skillsync.dto.learning.LearningResourceResponse;
import com.skillsync.entity.LearningResource;
import com.skillsync.entity.Skill;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.LearningResourceRepository;
import com.skillsync.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LearningResourceService {
    private final LearningResourceRepository resources;
    private final SkillRepository skills;

    public LearningResourceService(LearningResourceRepository resources, SkillRepository skills) {
        this.resources = resources;
        this.skills = skills;
    }

    @Transactional(readOnly = true)
    public List<LearningResourceResponse> getResources(Long skillId) {
        List<LearningResource> matches;
        if (skillId == null) {
            matches = resources.findByActiveTrueOrderByTitleAsc();
        } else {
            Skill skill = skills.findById(skillId)
                    .filter(value -> Boolean.TRUE.equals(value.getActive()))
                    .orElseThrow(() -> new SkillSyncException("Skill was not found.", HttpStatus.NOT_FOUND));
            matches = resources.findBySkillIdAndActiveTrueOrderByTitleAsc(skill.getId());
        }
        return matches.stream().map(resource -> new LearningResourceResponse(
                resource.getId(),
                resource.getTitle(),
                resource.getProvider(),
                resource.getUrl(),
                resource.getResourceType(),
                resource.getDifficulty(),
                resource.getDurationMinutes())).toList();
    }
}
