package com.webcrawler.extractor.controller;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/extractor")
public class ExtractorController {

    private final MeterRegistry registry;

    public ExtractorController(MeterRegistry registry) {
        this.registry = registry;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(Map.of(
                "service", "link-extractor",
                "pagesProcessed", getCounterValue("crawler.pages.processed"),
                "linksExtracted", getCounterValue("crawler.links.extracted")
        ));
    }

    private double getCounterValue(String name) {
        var counter = registry.find(name).counter();
        return counter != null ? counter.count() : 0.0;
    }
}
