package com.placementos.repository;

import com.placementos.entity.ResumeDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<ResumeDocument, Long> {

    Optional<ResumeDocument> findByIdAndUser_Id(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ResumeDocument r WHERE r.id = :id AND r.user.id = :userId")
    Optional<ResumeDocument> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    List<ResumeDocument> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    long countByUser_Id(Long userId);
}
