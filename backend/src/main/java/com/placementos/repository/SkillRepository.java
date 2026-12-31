package com.placementos.repository;

import com.placementos.entity.Skill;
import com.placementos.entity.SkillCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    Optional<Skill> findBySlug(String slug);

    Optional<Skill> findByNameIgnoreCase(String name);

    List<Skill> findAllByCategoryOrderByNameAsc(SkillCategory category);

    List<Skill> findAllByOrderByCategoryAscNameAsc();
}
