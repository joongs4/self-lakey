package com.lakey.refiner;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "lakey.refiner.input", name = "mode", havingValue = "KAFKA")
public class KafkaRefinerWorkerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaRefinerWorkerService.class);

    @Scheduled(fixedDelayString = "${lakey.refiner.worker.fixed-delay-ms:1000}")
    public void run() {
        log.warn("Refiner input mode is KAFKA, but Kafka consumer is not implemented yet in this build.");
    }
}
