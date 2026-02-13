package com.lakey.collector;

import com.lakey.model.RawEvent;
import com.lakey.store.DomainEventService;
import org.springframework.stereotype.Service;

@Service
public class CollectorService {

    private final DomainEventService domainEventService;

    public CollectorService(DomainEventService domainEventService) {
        this.domainEventService = domainEventService;
    }

    public boolean collect(RawEvent rawEvent) {
        return domainEventService.saveRawEventIfAbsent(rawEvent);
    }

    public long count() {
        return domainEventService.rawEventCount();
    }
}
