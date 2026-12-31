package com.placementos.repository;

import com.placementos.entity.ReadinessSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReadinessSnapshotRepository extends JpaRepository<ReadinessSnapshot, Long> {

    @Query("""
            SELECT s FROM ReadinessSnapshot s
            JOIN FETCH s.role
            WHERE s.user.id = :userId AND s.role.id = :roleId
            ORDER BY s.calculatedAt ASC, s.id ASC
            """)
    List<ReadinessSnapshot> findAllByUserIdAndRoleIdWithRoleOrderByCalculatedAtAsc(
            @Param("userId") Long userId,
            @Param("roleId") Long roleId
    );

    @Query("""
            SELECT s FROM ReadinessSnapshot s
            JOIN FETCH s.role
            WHERE s.user.id = :userId AND s.role.id = :roleId
            ORDER BY s.calculatedAt DESC, s.id DESC
            """)
    List<ReadinessSnapshot> findAllByUserIdAndRoleIdWithRoleOrderByCalculatedAtDesc(
            @Param("userId") Long userId,
            @Param("roleId") Long roleId
    );

    @Query("""
            SELECT s FROM ReadinessSnapshot s
            JOIN FETCH s.role
            WHERE s.user.id = :userId
            ORDER BY s.calculatedAt DESC, s.id DESC
            """)
    List<ReadinessSnapshot> findAllByUserIdWithRoleOrderByCalculatedAtDesc(@Param("userId") Long userId);
}
