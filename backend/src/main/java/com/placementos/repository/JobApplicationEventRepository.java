package com.placementos.repository;

import com.placementos.entity.JobApplicationEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobApplicationEventRepository extends JpaRepository<JobApplicationEvent, Long> {

    List<JobApplicationEvent> findAllByJobApplicationIdAndUserIdOrderByOccurredAtDescIdDesc(
            Long jobApplicationId,
            Long userId
    );

    List<JobApplicationEvent> findAllByUserIdAndNewStatusIsNotNull(Long userId);

    void deleteAllByJobApplicationIdAndUserId(Long jobApplicationId, Long userId);
}
