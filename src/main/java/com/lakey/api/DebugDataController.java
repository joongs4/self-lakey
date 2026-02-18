package com.lakey.api;

import com.lakey.store.DomainEventService;
import com.lakey.refiner.RefinerWorkerService;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/debug")
public class DebugDataController {

    private final DomainEventService domainEventService;
    private final Optional<RefinerWorkerService> refinerWorkerService;

    public DebugDataController(
            DomainEventService domainEventService,
            Optional<RefinerWorkerService> refinerWorkerService
    ) {
        this.domainEventService = domainEventService;
        this.refinerWorkerService = refinerWorkerService;
    }

    @GetMapping("/raw-events")
    public ResponseEntity<?> rawEvents(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) String status
    ) {
        try {
            return ResponseEntity.ok(domainEventService.getRawEvents(limit, status));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiExceptionHandler.ErrorResponse("invalid status. use NEW|PROCESSED|FAILED|SKIPPED"));
        }
    }

    @GetMapping("/timelines")
    public ResponseEntity<?> timelines(@RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(domainEventService.getTimelines(limit));
    }

    @GetMapping("/profiles")
    public ResponseEntity<?> profiles(@RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(domainEventService.getProfiles(limit));
    }

    @GetMapping("/timeline-summaries")
    public ResponseEntity<?> timelineSummaries(@RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(domainEventService.getTimelineSummaries(limit));
    }

    @PostMapping("/refiner:run-once")
    public ResponseEntity<?> runRefinerOnce() {
        if (refinerWorkerService.isEmpty()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiExceptionHandler.ErrorResponse("refiner polling worker is disabled (input.mode=KAFKA)"));
        }
        int processed = refinerWorkerService.get().runOnce();
        return ResponseEntity.ok(new RunOnceResponse(processed));
    }

    public record RunOnceResponse(int processedCount) {
    }
}
