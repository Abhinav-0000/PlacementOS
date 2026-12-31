package com.placementos.repository;

import com.placementos.entity.UserSkillAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserSkillAssessmentRepository extends JpaRepository<UserSkillAssessment, Long> {

    Optional<UserSkillAssessment> findByUser_IdAndSkill_Id(Long userId, Long skillId);

    @Query("""
            SELECT a FROM UserSkillAssessment a
            JOIN FETCH a.skill
            WHERE a.user.id = :userId
            ORDER BY a.skill.category ASC, a.skill.name ASC
            """)
    List<UserSkillAssessment> findAllByUserIdWithSkill(@Param("userId") Long userId);
}
