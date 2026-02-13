package com.lakey.refiner.converter;

import com.lakey.model.RawEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RawEventConverterRegistry {

    private final List<RawEventConverter> converters;

    public RawEventConverterRegistry(List<RawEventConverter> converterList) {
        this.converters = List.copyOf(converterList);
    }

    public List<RawEventConverter> findAllSupporting(RawEvent rawEvent) {
        if (rawEvent == null) {
            return Collections.emptyList();
        }
        List<RawEventConverter> matched = new ArrayList<>();
        for (RawEventConverter converter : converters) {
            if (converter.supports(rawEvent)) {
                matched.add(converter);
            }
        }
        return matched;
    }
}
