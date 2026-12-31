package com.placementos.repository;

import com.placementos.entity.UserCareerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserCareerProfileRepository extends JpaRepository<UserCareerProfile, Long> {

    Optional<UserCareerProfile> findByUser_Id(Long userId);

    @Query("""
            SELECT p FROM UserCareerProfile p
            JOIN FETCH p.targetRole
            WHERE p.user.id = :userId
            """)
    Optional<UserCareerProfile> findByUserIdWithRole(@Param("userId") Long userId);
}
