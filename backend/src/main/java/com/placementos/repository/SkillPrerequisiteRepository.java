package com.placementos.repository;

import com.placementos.entity.SkillPrerequisite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SkillPrerequisiteRepository extends JpaRepository<SkillPrerequisite, Long> {

    boolean existsBySkill_IdAndPrerequisiteSkill_Id(Long skillId, Long prerequisiteSkillId);

    @Query("""
            SELECT sp FROM SkillPrerequisite sp
            JOIN FETCH sp.skill
            JOIN FETCH sp.prerequisiteSkill
            """)
    List<SkillPrerequisite> findAllWithSkills();

    @Query("""
            SELECT sp FROM SkillPrerequisite sp
            JOIN FETCH sp.skill
            JOIN FETCH sp.prerequisiteSkill
            WHERE sp.skill.id IN :skillIds
            """)
    List<SkillPrerequisite> findAllBySkillIdsWithSkills(@Param("skillIds") Collection<Long> skillIds);
}
