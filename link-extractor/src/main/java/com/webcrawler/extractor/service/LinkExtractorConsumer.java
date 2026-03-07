package com.webcrawler.extractor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LinkExtractorConsumer {

    private static final Logger log = LoggerFactory.getLogger(LinkExtractorConsumer.class);

    private final LinkExtractionService extractionService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final Counter pagesProcessedCounter;

    public LinkExtractorConsumer(
            LinkExtractionService extractionService,
            KafkaTemplate<String, String> kafkaTemplate,
            MeterRegistry registry) {
        this.extractionService = extractionService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = new ObjectMapper();
        this.pagesProcessedCounter = Counter.builder("crawler.pages.processed")
                .description("Pages processed for link extraction")
                .register(registry);
    }

    @KafkaListener(topics = "downloaded-pages", groupId = "link-extractor-group")
    public void onPageDownloaded(String message) {
        try {
            JsonNode json = objectMapper.readTree(message);
            String url = json.get("url").asText();
            String content = json.get("content").asText();

            List<String> links = extractionService.extractLinks(content, url);
            for (String link : links) {
                kafkaTemplate.send("extracted-links", link);
            }

            pagesProcessedCounter.increment();
            log.debug("Extracted {} links from {}", links.size(), url);
        } catch (Exception e) {
            log.error("Failed to process downloaded page", e);
        }
    }
}
