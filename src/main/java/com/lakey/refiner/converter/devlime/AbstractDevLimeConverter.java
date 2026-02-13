package com.lakey.refiner.converter.devlime;

import com.lakey.model.RawEvent;
import com.lakey.refiner.converter.ConverterSupport;
import com.lakey.refiner.converter.RawEventConverter;

public abstract class AbstractDevLimeConverter extends ConverterSupport implements RawEventConverter {

    private final String eventType;

    protected AbstractDevLimeConverter(String eventType) {
        this.eventType = eventType;
    }

    @Override
    public boolean supports(RawEvent rawEvent) {
        if (rawEvent == null) return false;
        return "devlime".equalsIgnoreCase(rawEvent.sourceSystem())
                && eventType.equalsIgnoreCase(rawEvent.eventType());
    }
}
