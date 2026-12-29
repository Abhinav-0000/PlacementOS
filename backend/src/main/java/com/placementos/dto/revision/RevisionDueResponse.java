package com.placementos.dto.revision;

import java.util.List;

public record RevisionDueResponse(
        String timezone,
        List<RevisionItemResponse> overdue,
        List<RevisionItemResponse> dueToday,
        List<RevisionItemResponse> awaitingFirstReview
) {
}
