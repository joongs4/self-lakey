package com.lakey.refiner;

import com.lakey.model.RawEvent;
import com.lakey.model.Profile;
import com.lakey.model.Timeline;
import com.lakey.refiner.converter.RawEventConverter;
import com.lakey.refiner.converter.RawEventConverterRegistry;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RefinerService {

    private final RawEventConverterRegistry converterRegistry;

    public RefinerService(RawEventConverterRegistry converterRegistry) {
        this.converterRegistry = converterRegistry;
    }

    public ConversionResult refine(RawEvent rawEvent) {
        List<RawEventConverter> matched = converterRegistry.findAllSupporting(rawEvent);
        if (matched.isEmpty()) {
            return ConversionResult.skipped(
                    "no converter for sourceSystem=%s eventType=%s".formatted(
                            rawEvent.sourceSystem(),
                            rawEvent.eventType()
                    )
            );
        }

        List<Timeline> timelines = new ArrayList<>();
        List<Profile> profiles = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (RawEventConverter converter : matched) {
            ConversionResult result = converter.convert(rawEvent);
            timelines.addAll(result.timelines());
            profiles.addAll(result.profiles());
            errors.addAll(result.errors());
        }

        return ConversionResult.converted(timelines, profiles, errors);
    }
}
