package com.placementos.dto.job;

import com.placementos.entity.JobApplicationEvent;
import com.placementos.entity.JobApplicationStatus;
import com.placementos.entity.JobEventType;

import java.time.Instant;

public record JobTimelineEventResponse(
        Long id,
        JobEventType eventType,
        JobApplicationStatus previousStatus,
        JobApplicationStatus newStatus,
        String title,
        String details,
        Instant occurredAt
) {
    public static JobTimelineEventResponse from(JobApplicationEvent event) {
        return new JobTimelineEventResponse(
                event.getId(),
                event.getEventType(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getTitle(),
                event.getDetails(),
                event.getOccurredAt()
        );
    }
}
