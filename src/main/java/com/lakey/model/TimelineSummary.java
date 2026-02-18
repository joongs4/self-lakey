package com.lakey.model;

import java.time.OffsetDateTime;

public record TimelineSummary(
        String summaryId,
        String subjectType,
        String subjectId,
        String category,
        String periodType,
        OffsetDateTime summarizedFrom,
        OffsetDateTime summarizedTo,
        String description,
        int version,
        OffsetDateTime registeredOn,
        OffsetDateTime modifiedOn
) {
}
