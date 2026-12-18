package com.skillsync.service;

import com.skillsync.dto.career.*;
import com.skillsync.dto.skill.ProficiencyLevel;
import com.skillsync.entity.CareerRole;
import com.skillsync.entity.RoleSkillRequirement;
import com.skillsync.entity.Skill;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.CareerRoleRepository;
import com.skillsync.repository.RoleSkillRequirementRepository;
import com.skillsync.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CareerRoleService {
    private final CareerRoleRepository careerRoles;
    private final RoleSkillRequirementRepository requirements;
    private final SkillRepository skills;

    public CareerRoleService(
            CareerRoleRepository careerRoles,
            RoleSkillRequirementRepository requirements,
            SkillRepository skills) {
        this.careerRoles = careerRoles;
        this.requirements = requirements;
        this.skills = skills;
    }

    @Transactional(readOnly = true)
    public List<CareerRoleResponse> search(String search) {
        List<CareerRole> results = search == null || search.isBlank()
                ? careerRoles.findByActiveTrueOrderByNameAsc()
                : careerRoles.findByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(search.trim());
        return results.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CareerRoleResponse get(Long roleId) {
        return toResponse(findActiveRole(roleId));
    }

    @Transactional(readOnly = true)
    public CareerRoleComparisonResponse compare(Long firstRoleId, Long secondRoleId) {
        if (firstRoleId.equals(secondRoleId)) {
            throw new SkillSyncException("Choose two different career roles to compare.", HttpStatus.BAD_REQUEST);
        }
        CareerRole first = findActiveRole(firstRoleId);
        CareerRole second = findActiveRole(secondRoleId);
        List<RoleSkillRequirement> firstRequirements = requirements.findByCareerRoleId(firstRoleId);
        List<RoleSkillRequirement> secondRequirements = requirements.findByCareerRoleId(secondRoleId);
        Map<Long, RoleSkillRequirement> secondBySkill = secondRequirements.stream()
                .collect(Collectors.toMap(item -> item.getSkill().getId(), Function.identity()));

        List<SharedRoleSkillResponse> common = firstRequirements.stream()
                .filter(item -> secondBySkill.containsKey(item.getSkill().getId()))
                .map(item -> new SharedRoleSkillResponse(
                        item.getSkill().getId(),
                        item.getSkill().getName(),
                        ProficiencyLevel.fromRank(item.getRequiredLevel()),
                        ProficiencyLevel.fromRank(secondBySkill.get(item.getSkill().getId()).getRequiredLevel())))
                .sorted((left, right) -> left.skillName().compareToIgnoreCase(right.skillName()))
                .toList();

        List<RoleSkillResponse> firstOnly = firstRequirements.stream()
                .filter(item -> !secondBySkill.containsKey(item.getSkill().getId()))
                .map(this::toSkillResponse)
                .toList();
        HashSet<Long> firstIds = firstRequirements.stream()
                .map(item -> item.getSkill().getId())
                .collect(Collectors.toCollection(HashSet::new));
        List<RoleSkillResponse> secondOnly = secondRequirements.stream()
                .filter(item -> !firstIds.contains(item.getSkill().getId()))
                .map(this::toSkillResponse)
                .toList();
        return new CareerRoleComparisonResponse(
                toResponse(first), toResponse(second), common, firstOnly, secondOnly);
    }

    @Transactional
    public CareerRoleResponse create(CareerRoleRequest request) {
        CareerRole role = new CareerRole();
        applyRoleFields(role, request);
        role.setActive(true);
        CareerRole saved = careerRoles.save(role);
        replaceRequirements(saved, request.requiredSkills());
        return toResponse(saved);
    }

    @Transactional
    public CareerRoleResponse update(Long roleId, CareerRoleRequest request) {
        CareerRole role = findActiveRole(roleId);
        applyRoleFields(role, request);
        CareerRole saved = careerRoles.save(role);
        replaceRequirements(saved, request.requiredSkills());
        return toResponse(saved);
    }

    @Transactional
    public void deactivate(Long roleId) {
        CareerRole role = careerRoles.findById(roleId)
                .orElseThrow(() -> new SkillSyncException("Career role was not found.", HttpStatus.NOT_FOUND));
        role.setActive(false);
        careerRoles.save(role);
    }

    private void replaceRequirements(CareerRole role, List<RoleSkillRequest> requested) {
        List<Long> skillIds = requested.stream().map(RoleSkillRequest::skillId).toList();
        if (new HashSet<>(skillIds).size() != skillIds.size()) {
            throw new SkillSyncException("Each required skill can appear only once.", HttpStatus.BAD_REQUEST);
        }
        Map<Long, Skill> activeSkills = skills.findAllById(skillIds).stream()
                .filter(skill -> Boolean.TRUE.equals(skill.getActive()))
                .collect(Collectors.toMap(Skill::getId, Function.identity()));
        if (activeSkills.size() != skillIds.size()) {
            throw new SkillSyncException("One or more required skills were not found.", HttpStatus.BAD_REQUEST);
        }

        requirements.deleteByCareerRoleId(role.getId());
        List<RoleSkillRequirement> rows = requested.stream().map(item -> {
            RoleSkillRequirement requirement = new RoleSkillRequirement();
            requirement.setCareerRole(role);
            requirement.setSkill(activeSkills.get(item.skillId()));
            requirement.setRequiredLevel(item.requiredLevel());
            requirement.setCore(item.core());
            return requirement;
        }).toList();
        requirements.saveAll(rows);
    }

    private void applyRoleFields(CareerRole role, CareerRoleRequest request) {
        role.setName(request.name().trim());
        role.setDescription(blankToNull(request.description()));
        role.setDemandLevel(blankToNull(request.demandLevel()));
        role.setIconClass(blankToNull(request.iconClass()));
    }

    private CareerRole findActiveRole(Long roleId) {
        CareerRole role = careerRoles.findById(roleId)
                .orElseThrow(() -> new SkillSyncException("Career role was not found.", HttpStatus.NOT_FOUND));
        if (!Boolean.TRUE.equals(role.getActive())) {
            throw new SkillSyncException("Career role is not active.", HttpStatus.NOT_FOUND);
        }
        return role;
    }

    private CareerRoleResponse toResponse(CareerRole role) {
        List<RoleSkillResponse> roleRequirements = requirements.findByCareerRoleId(role.getId()).stream()
                .map(this::toSkillResponse)
                .sorted((left, right) -> left.skillName().compareToIgnoreCase(right.skillName()))
                .toList();
        return new CareerRoleResponse(
                role.getId(), role.getName(), role.getDescription(), role.getDemandLevel(), roleRequirements);
    }

    private RoleSkillResponse toSkillResponse(RoleSkillRequirement requirement) {
        return new RoleSkillResponse(
                requirement.getSkill().getId(),
                requirement.getSkill().getName(),
                requirement.getSkill().getCategory(),
                ProficiencyLevel.fromRank(requirement.getRequiredLevel()),
                Boolean.TRUE.equals(requirement.getCore()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
