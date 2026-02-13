package com.lakey.model;

import java.time.OffsetDateTime;
import java.util.List;

public record Timeline(
        String timelineId,
        String subjectType,
        String subjectId,
        String category,
        OffsetDateTime occurredAt,
        String description,
        String relatedEntityType,
        String relatedEntityId,
        String sourceSystem,
        List<String> sourceEventIds
) {
}
