package com.lakey.refiner.converter;

import com.lakey.model.Profile;
import com.lakey.model.RawEvent;
import com.lakey.model.Timeline;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public abstract class ConverterSupport {

    protected Timeline timeline(
            RawEvent e,
            String subjectType,
            String subjectId,
            String category,
            String description,
            String relatedEntityType,
            String relatedEntityId
    ) {
        return new Timeline(
                "tl_" + UUID.randomUUID(),
                subjectType,
                subjectId,
                category,
                e.occurredAt(),
                oneLine(description),
                relatedEntityType,
                relatedEntityId,
                e.sourceSystem(),
                List.of(e.eventId())
        );
    }

    protected Profile profile(
            RawEvent e,
            String profileId,
            String subjectType,
            String subjectId,
            String category,
            Map<String, Object> content
    ) {
        return new Profile(
                profileId,
                subjectType,
                subjectId,
                category,
                e.occurredAt(),
                content,
                e.sourceSystem(),
                List.of(e.eventId()),
                OffsetDateTime.now()
        );
    }

    protected static String req(Map<String, Object> payload, String key, List<String> errors) {
        if (payload == null) {
            errors.add("payload is null: required key=" + key);
            return null;
        }
        Object value = payload.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            errors.add("required payload key missing: " + key);
            return null;
        }
        return String.valueOf(value);
    }

    protected static String opt(Map<String, Object> payload, String key) {
        if (payload == null) return null;
        Object value = payload.get(key);
        return value == null ? null : String.valueOf(value);
    }

    protected static String nullToDash(String value) {
        return (value == null || value.isBlank()) ? "-" : value;
    }

    protected static String oneLine(String value) {
        if (value == null) return "";
        return value.replaceAll("\\s+", " ").trim();
    }
}
