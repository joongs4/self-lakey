package com.lakey.model;

import java.time.OffsetDateTime;
import java.util.Map;

public record RawEvent(
        String sourceSystem,
        String eventId,
        String eventType,
        OffsetDateTime occurredAt,
        Map<String, Object> payload,
        Map<String, Object> metadata,
        OffsetDateTime ingestedAt,
        Status status
) {
    public enum Status {
        NEW,
        PROCESSED,
        FAILED,
        SKIPPED
    }
}
