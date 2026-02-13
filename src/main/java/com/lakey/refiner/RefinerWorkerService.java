package com.lakey.refiner;

import com.lakey.store.DomainEventService;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "lakey.refiner.input", name = "mode", havingValue = "POLLING", matchIfMissing = true)
public class RefinerWorkerService {

    private final DomainEventService domainEventService;
    private final RefinerExecutionService refinerExecutionService;
    private final int batchSize;
    private final AtomicBoolean workerLock = new AtomicBoolean(false);

    public RefinerWorkerService(
            DomainEventService domainEventService,
            RefinerExecutionService refinerExecutionService,
            @Value("${lakey.refiner.worker.batch-size:50}") int batchSize
    ) {
        this.domainEventService = domainEventService;
        this.refinerExecutionService = refinerExecutionService;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${lakey.refiner.worker.fixed-delay-ms:1000}")
    public void processNewRawEvents() {
        runOnce();
    }

    public int runOnce() {
        if (!workerLock.compareAndSet(false, true)) {
            return 0;
        }
        try {
            List<DomainEventService.PendingRawEvent> pending =
                    domainEventService.findPendingRawEvents(batchSize);
            for (DomainEventService.PendingRawEvent p : pending) {
                refinerExecutionService.processPendingRawEvent(p);
            }
            return pending.size();
        } finally {
            workerLock.set(false);
        }
    }
}
