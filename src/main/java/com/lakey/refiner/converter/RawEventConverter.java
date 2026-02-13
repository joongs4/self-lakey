package com.lakey.refiner.converter;

import com.lakey.model.RawEvent;
import com.lakey.refiner.ConversionResult;

public interface RawEventConverter {
    boolean supports(RawEvent rawEvent);
    ConversionResult convert(RawEvent rawEvent);
}
