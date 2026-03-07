package org.webcrawler.seen.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class UrlSeenConsumer {

    private static final Logger log = LoggerFactory.getLogger(UrlSeenConsumer.class);

    private final UrlSeenService urlSeenService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public UrlSeenConsumer(UrlSeenService urlSeenService, KafkaTemplate<String, String> kafkaTemplate) {
        this.urlSeenService = urlSeenService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "valid-urls", groupId = "url-seen-group")
    public void onValidUrl(String url) {
        if (urlSeenService.isNewUrl(url)) {
            urlSeenService.markAsSeen(url);
            // Pass the full URL to frontier (prepend https:// if needed)
            String fullUrl = url.startsWith("http") ? url : "https://" + url;
            kafkaTemplate.send("filtered-urls", fullUrl);
            log.debug("New URL discovered: {}", url);
        }
    }
}
