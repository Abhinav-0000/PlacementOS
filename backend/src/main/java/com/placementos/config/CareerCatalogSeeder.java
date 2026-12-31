package com.placementos.config;

import com.placementos.entity.CareerRole;
import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.Skill;
import com.placementos.entity.SkillPrerequisite;
import com.placementos.repository.CareerRoleRepository;
import com.placementos.repository.RoleSkillRequirementRepository;
import com.placementos.repository.SkillPrerequisiteRepository;
import com.placementos.repository.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Idempotently seeds the Phase 7A career role catalogue, canonical skills,
 * prerequisite DAG edges, and role-to-skill requirements on application startup.
 * Existing rows are preserved without overwriting customizations.
 */
@Component
public class CareerCatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CareerCatalogSeeder.class);

    private final CareerRoleRepository roleRepository;
    private final SkillRepository skillRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;
    private final RoleSkillRequirementRepository requirementRepository;

    public CareerCatalogSeeder(
            CareerRoleRepository roleRepository,
            SkillRepository skillRepository,
            SkillPrerequisiteRepository prerequisiteRepository,
            RoleSkillRequirementRepository requirementRepository
    ) {
        this.roleRepository = roleRepository;
        this.skillRepository = skillRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.requirementRepository = requirementRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedCatalogue();
    }

    @Transactional
    public void seedCatalogue() {
        CareerCatalogDefinitions.validateCatalogue();

        Map<String, CareerRole> rolesByCode = new HashMap<>();
        int rolesCreated = 0;
        for (CareerCatalogDefinitions.RoleDef def : CareerCatalogDefinitions.ROLES) {
            CareerRole role = roleRepository.findByCode(def.code()).orElse(null);
            if (role == null) {
                role = roleRepository.save(new CareerRole(
                        def.code(),
                        def.name(),
                        def.tagline(),
                        def.description(),
                        def.dsaTargetPoints(),
                        def.displayOrder()
                ));
                rolesCreated++;
            }
            rolesByCode.put(def.code(), role);
        }

        Map<String, Skill> skillsBySlug = new HashMap<>();
        int skillsCreated = 0;
        for (CareerCatalogDefinitions.SkillDef def : CareerCatalogDefinitions.SKILLS) {
            Skill skill = skillRepository.findBySlug(def.slug()).orElse(null);
            if (skill == null) {
                skill = skillRepository.save(new Skill(
                        def.slug(),
                        def.name(),
                        def.category(),
                        def.description(),
                        def.estimatedHours(),
                        def.resourceHint(),
                        def.coreCs()
                ));
                skillsCreated++;
            }
            skillsBySlug.put(def.slug(), skill);
        }

        int prereqsCreated = 0;
        for (CareerCatalogDefinitions.PrerequisiteDef edge : CareerCatalogDefinitions.PREREQUISITES) {
            Skill skill = skillsBySlug.get(edge.skillSlug());
            Skill prereq = skillsBySlug.get(edge.prerequisiteSlug());
            if (!prerequisiteRepository.existsBySkill_IdAndPrerequisiteSkill_Id(skill.getId(), prereq.getId())) {
                prerequisiteRepository.save(new SkillPrerequisite(skill, prereq));
                prereqsCreated++;
            }
        }

        int reqsCreated = 0;
        for (CareerCatalogDefinitions.RoleRequirementDef def : CareerCatalogDefinitions.ROLE_REQUIREMENTS) {
            CareerRole role = rolesByCode.get(def.roleCode());
            Skill skill = skillsBySlug.get(def.skillSlug());
            if (!requirementRepository.existsByRole_IdAndSkill_Id(role.getId(), skill.getId())) {
                requirementRepository.save(new RoleSkillRequirement(
                        role,
                        skill,
                        def.requiredLevel(),
                        def.weight(),
                        def.priorityTier(),
                        def.required()
                ));
                reqsCreated++;
            }
        }

        if (rolesCreated > 0 || skillsCreated > 0 || prereqsCreated > 0 || reqsCreated > 0) {
            log.info(
                    "Seeded Phase 7A career catalogue: {} roles, {} skills, {} prerequisites, {} requirements",
                    rolesCreated, skillsCreated, prereqsCreated, reqsCreated
            );
        }
    }
}
