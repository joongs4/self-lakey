package com.lakey.refiner;

import com.lakey.model.Profile;
import com.lakey.model.Timeline;
import java.util.Collections;
import java.util.List;

public record ConversionResult(
        List<Timeline> timelines,
        List<Profile> profiles,
        List<String> errors,
        boolean skipped,
        String skipReason
) {
    public static ConversionResult converted(List<Timeline> timelines, List<Profile> profiles, List<String> errors) {
        return new ConversionResult(
                nullSafe(timelines),
                nullSafe(profiles),
                nullSafe(errors),
                false,
                null
        );
    }

    public static ConversionResult skipped(String reason) {
        return new ConversionResult(List.of(), List.of(), List.of(), true, reason);
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? Collections.emptyList() : list;
    }
}
