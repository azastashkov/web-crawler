package org.webcrawler.downloader.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class FrontierClient {

    private static final Logger log = LoggerFactory.getLogger(FrontierClient.class);
    private final RestClient restClient;

    public FrontierClient(@Value("${downloader.frontier-url:http://url-frontier:8081}") String frontierUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(frontierUrl)
                .build();
    }

    public List<String> fetchUrls(int count) {
        try {
            List<String> urls = restClient.get()
                    .uri("/api/v1/frontier/next?count={count}", count)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return urls != null ? urls : List.of();
        } catch (Exception e) {
            log.error("Failed to fetch URLs from frontier", e);
            return List.of();
        }
    }
}
