package com.lakey.api;

import com.lakey.brain.AnalysisJobService;
import com.lakey.collector.CollectorService;
import com.lakey.model.RawEvent;
import com.lakey.store.DomainEventService;
import java.time.OffsetDateTime;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/raw-events")
public class RawEventIngestController {

    private final CollectorService collectorService;
    private final DomainEventService domainEventService;
    private final AnalysisJobService analysisJobService;

    public RawEventIngestController(
            CollectorService collectorService,
            DomainEventService domainEventService,
            AnalysisJobService analysisJobService
    ) {
        this.collectorService = collectorService;
        this.domainEventService = domainEventService;
        this.analysisJobService = analysisJobService;
    }

    @PostMapping(":ingest")
    public ResponseEntity<IngestResponse> ingest(@RequestBody RawEventRequest req) {
        RawEvent rawEvent = new RawEvent(
                req.sourceSystem(),
                req.eventId(),
                req.eventType(),
                req.occurredAt(),
                req.payload(),
                req.metadata(),
                OffsetDateTime.now(),
                RawEvent.Status.NEW
        );

        boolean accepted = collectorService.collect(rawEvent);
        IngestResponse response = new IngestResponse(
                accepted ? "ACCEPTED" : "DUPLICATE",
                rawEvent.sourceSystem(),
                rawEvent.eventId()
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping("/state")
    public StateResponse state() {
        return new StateResponse(
                domainEventService.rawEventCount(),
                domainEventService.rawEventNewCount(),
                domainEventService.rawEventProcessedCount(),
                domainEventService.rawEventFailedCount(),
                domainEventService.rawEventSkippedCount(),
                domainEventService.timelineCount(),
                domainEventService.profileCount(),
                analysisJobService.count()
        );
    }

    @PostMapping("/{sourceSystem}/{eventId}:requeue")
    public ResponseEntity<RequeueResponse> requeue(
            @PathVariable String sourceSystem,
            @PathVariable String eventId
    ) {
        boolean queued = domainEventService.requeueRawEvent(sourceSystem, eventId);
        if (!queued) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new RequeueResponse("NOT_FOUND", sourceSystem, eventId));
        }
        return ResponseEntity.ok(new RequeueResponse("REQUEUED", sourceSystem, eventId));
    }

    public record RawEventRequest(
            String sourceSystem,
            String eventId,
            String eventType,
            OffsetDateTime occurredAt,
            Map<String, Object> payload,
            Map<String, Object> metadata
    ) {
    }

    public record StateResponse(
            long rawEventCount,
            long rawEventNewCount,
            long rawEventProcessedCount,
            long rawEventFailedCount,
            long rawEventSkippedCount,
            long timelineCount,
            long profileCount,
            long analysisJobCount
    ) {
    }

    public record IngestResponse(
            String status,
            String sourceSystem,
            String eventId
    ) {
    }

    public record RequeueResponse(
            String status,
            String sourceSystem,
            String eventId
    ) {
    }
}
