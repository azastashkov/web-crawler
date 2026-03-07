package org.webcrawler.seed.controller;

import org.webcrawler.seed.dto.SeedUrlRequest;
import org.webcrawler.seed.dto.SeedUrlResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/seeds")
public class SeedUrlController {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Counter acceptedCounter;

    public SeedUrlController(KafkaTemplate<String, String> kafkaTemplate, MeterRegistry registry) {
        this.kafkaTemplate = kafkaTemplate;
        this.acceptedCounter = Counter.builder("crawler.seeds.accepted")
                .description("Total seed URLs accepted")
                .register(registry);
    }

    @PostMapping
    public ResponseEntity<SeedUrlResponse> submitSeeds(@RequestBody SeedUrlRequest request) {
        if (request.urls() == null || request.urls().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(new SeedUrlResponse(0, "No URLs provided"));
        }

        int accepted = 0;
        for (String url : request.urls()) {
            if (isValidUrl(url)) {
                kafkaTemplate.send("seed-urls", extractHost(url), url);
                accepted++;
                acceptedCounter.increment();
            }
        }

        return ResponseEntity.ok(
                new SeedUrlResponse(accepted, accepted + " seed URLs accepted"));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "service", "seed-url-controller",
                "status", "running",
                "totalAccepted", (long) acceptedCounter.count()
        ));
    }

    private boolean isValidUrl(String url) {
        if (url == null || url.isBlank()) return false;
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            return ("http".equals(scheme) || "https".equals(scheme)) && uri.getHost() != null;
        } catch (Exception e) {
            return false;
        }
    }

    private String extractHost(String url) {
        try {
            return URI.create(url).getHost();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
