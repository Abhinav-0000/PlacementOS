package com.placementos;

import com.placementos.config.CareerCatalogDefinitions;
import com.placementos.entity.ProficiencyLevel;
import com.placementos.entity.SkillPriorityTier;
import com.placementos.service.SkillMatchingEngine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CareerCatalogDagTest {

    @Test
    void catalogueIsReferentiallyValidAndStrictlyAcyclic() {
        CareerCatalogDefinitions.validateCatalogue();

        assertThat(CareerCatalogDefinitions.ROLES)
                .extracting(CareerCatalogDefinitions.RoleDef::code)
                .containsExactly("JAVA_BACKEND", "FRONTEND", "FULL_STACK", "SDE", "DATA_ANALYST");

        assertThat(CareerCatalogDefinitions.SKILLS).hasSize(55);
        assertThat(CareerCatalogDefinitions.PREREQUISITES).isNotEmpty();
        assertThat(CareerCatalogDefinitions.ROLE_REQUIREMENTS).isNotEmpty();
    }

    @Test
    void everySeededSkillNameMatchesSkillMatchingEngineCanonicalName() {
        SkillMatchingEngine engine = new SkillMatchingEngine();

        for (CareerCatalogDefinitions.SkillDef skill : CareerCatalogDefinitions.SKILLS) {
            List<String> extracted = engine.extractSkills("Candidate knows " + skill.name() + ".");
            assertThat(extracted)
                    .as("Skill '%s' (%s) must be recognized verbatim by SkillMatchingEngine", skill.name(), skill.slug())
                    .contains(skill.name());
        }
    }

    @Test
    void everyCareerRoleHasCoreRequiredSkills() {
        for (CareerCatalogDefinitions.RoleDef role : CareerCatalogDefinitions.ROLES) {
            Set<String> coreRequired = CareerCatalogDefinitions.ROLE_REQUIREMENTS.stream()
                    .filter(r -> r.roleCode().equals(role.code()))
                    .filter(r -> r.required() && r.priorityTier() == SkillPriorityTier.CORE)
                    .map(CareerCatalogDefinitions.RoleRequirementDef::skillSlug)
                    .collect(Collectors.toSet());

            assertThat(coreRequired)
                    .as("Role %s should have at least 5 core required skills", role.code())
                    .hasSizeGreaterThanOrEqualTo(5);
        }
    }

    @Test
    void proficiencyScaleCoversZeroThroughFourAndRejectsOutOfRangeValues() {
        assertThat(ProficiencyLevel.fromCode(0)).isEqualTo(ProficiencyLevel.NONE);
        assertThat(ProficiencyLevel.fromCode(1)).isEqualTo(ProficiencyLevel.AWARENESS);
        assertThat(ProficiencyLevel.fromCode(2)).isEqualTo(ProficiencyLevel.BEGINNER);
        assertThat(ProficiencyLevel.fromCode(3)).isEqualTo(ProficiencyLevel.INTERMEDIATE);
        assertThat(ProficiencyLevel.fromCode(4)).isEqualTo(ProficiencyLevel.ADVANCED);

        assertThatThrownBy(() -> ProficiencyLevel.fromCode(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ProficiencyLevel.fromCode(5))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
