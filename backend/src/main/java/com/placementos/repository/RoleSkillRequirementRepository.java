package com.placementos.repository;

import com.placementos.entity.RoleSkillRequirement;
import com.placementos.entity.SkillPriorityTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleSkillRequirementRepository extends JpaRepository<RoleSkillRequirement, Long> {

    boolean existsByRole_IdAndSkill_Id(Long roleId, Long skillId);

    @Query("""
            SELECT r FROM RoleSkillRequirement r
            JOIN FETCH r.skill
            WHERE r.role.id = :roleId
            ORDER BY r.required DESC, r.weight DESC, r.skill.name ASC
            """)
    List<RoleSkillRequirement> findAllByRoleIdWithSkill(@Param("roleId") Long roleId);

    Optional<RoleSkillRequirement> findByRole_IdAndSkill_Id(Long roleId, Long skillId);

    @Query("""
            SELECT r.role.id AS roleId, COUNT(r.id) AS total
            FROM RoleSkillRequirement r
            GROUP BY r.role.id
            """)
    List<RoleSkillCount> countGroupedByRoleId();

    @Query("""
            SELECT r.role.id AS roleId, COUNT(r.id) AS total
            FROM RoleSkillRequirement r
            WHERE r.priorityTier = :priorityTier AND r.required = true
            GROUP BY r.role.id
            """)
    List<RoleSkillCount> countRequiredByPriorityTierGroupedByRoleId(@Param("priorityTier") SkillPriorityTier priorityTier);

    long countByRole_Id(Long roleId);

    interface RoleSkillCount {
        Long getRoleId();
        long getTotal();
    }
}
