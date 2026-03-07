package com.webcrawler.filter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class UrlFilterConsumer {

    private static final Logger log = LoggerFactory.getLogger(UrlFilterConsumer.class);

    private final UrlFilterService filterService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public UrlFilterConsumer(UrlFilterService filterService, KafkaTemplate<String, String> kafkaTemplate) {
        this.filterService = filterService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "extracted-links", groupId = "url-filter-group")
    public void onLinkExtracted(String url) {
        if (filterService.isValid(url)) {
            kafkaTemplate.send("valid-urls", url);
            log.debug("URL passed filter: {}", url);
        }
    }
}
