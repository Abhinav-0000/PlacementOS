package com.placementos.repository;

import com.placementos.entity.UserRoadmapItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRoadmapItemRepository extends JpaRepository<UserRoadmapItem, Long> {

    Optional<UserRoadmapItem> findByIdAndUser_Id(Long id, Long userId);

    Optional<UserRoadmapItem> findByUser_IdAndRole_IdAndSkill_Id(Long userId, Long roleId, Long skillId);

    @Query("""
            SELECT i FROM UserRoadmapItem i
            JOIN FETCH i.skill
            WHERE i.user.id = :userId AND i.role.id = :roleId
            ORDER BY i.stepOrder ASC, i.id ASC
            """)
    List<UserRoadmapItem> findAllByUserIdAndRoleIdWithSkillOrderByStepOrder(
            @Param("userId") Long userId,
            @Param("roleId") Long roleId
    );

    long countByUser_IdAndRole_Id(Long userId, Long roleId);
}
