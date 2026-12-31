package com.placementos.dto.career;

import com.placementos.entity.RoadmapItemStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateRoadmapItemStatusRequest(
        @NotNull(message = "Roadmap item status is required")
        RoadmapItemStatus status
) {
}
