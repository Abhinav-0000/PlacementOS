package com.placementos.repository;

import com.placementos.entity.CareerRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CareerRoleRepository extends JpaRepository<CareerRole, Long> {

    Optional<CareerRole> findByCode(String code);

    List<CareerRole> findAllByOrderByDisplayOrderAscNameAsc();
}
