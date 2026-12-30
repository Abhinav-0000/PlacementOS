package com.placementos.dto.job;

import java.util.List;

public record JobApplicationDetailResponse(
        JobApplicationResponse application,
        List<JobRoundResponse> rounds,
        List<JobTimelineEventResponse> timeline
) {
}
