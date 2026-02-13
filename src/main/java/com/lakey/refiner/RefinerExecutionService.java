package com.lakey.refiner;

import com.lakey.store.DomainEventService;
import org.springframework.stereotype.Service;

@Service
public class RefinerExecutionService {

    private final RefinerService refinerService;
    private final DomainEventService domainEventService;

    public RefinerExecutionService(RefinerService refinerService, DomainEventService domainEventService) {
        this.refinerService = refinerService;
        this.domainEventService = domainEventService;
    }

    public void processPendingRawEvent(DomainEventService.PendingRawEvent pending) {
        try {
            ConversionResult conversion = refinerService.refine(pending.rawEvent());
            if (conversion.skipped()) {
                domainEventService.completeRefinementSkipped(
                        pending.rawEventDbId(),
                        conversion.skipReason()
                );
            } else if (conversion.errors().isEmpty()) {
                domainEventService.completeRefinementSuccess(
                        pending.rawEventDbId(),
                        conversion.timelines(),
                        conversion.profiles()
                );
            } else {
                domainEventService.completeRefinementFailure(
                        pending.rawEventDbId(),
                        String.join("; ", conversion.errors())
                );
            }
        } catch (Exception e) {
            domainEventService.completeRefinementFailure(pending.rawEventDbId(), e.getMessage());
        }
    }
}
