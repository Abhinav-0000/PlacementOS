package com.placementos.repository;

import com.placementos.entity.DsaProblem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface DsaProblemRepository
        extends JpaRepository<DsaProblem, Long>, JpaSpecificationExecutor<DsaProblem> {

    Optional<DsaProblem> findByIdAndUserId(Long id, Long userId);

    List<DsaProblem> findAllByUserIdOrderByUpdatedAtDesc(Long userId);
}
