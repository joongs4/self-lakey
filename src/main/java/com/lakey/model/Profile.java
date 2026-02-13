package com.lakey.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record Profile(
        String profileId,
        String subjectType,
        String subjectId,
        String category,
        OffsetDateTime occurredAt,
        Map<String, Object> content,
        String sourceSystem,
        List<String> sourceEventIds,
        OffsetDateTime updatedAt
) {
}
