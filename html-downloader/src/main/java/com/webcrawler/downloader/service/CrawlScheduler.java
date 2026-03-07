package com.webcrawler.downloader.service;

import com.webcrawler.downloader.client.FrontierClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ExecutorService;

@Component
public class CrawlScheduler {

    private static final Logger log = LoggerFactory.getLogger(CrawlScheduler.class);

    private final FrontierClient frontierClient;
    private final DownloadService downloadService;
    private final RobotsTxtService robotsTxtService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ExecutorService executorService;
    private final int batchSize;

    public CrawlScheduler(
            FrontierClient frontierClient,
            DownloadService downloadService,
            RobotsTxtService robotsTxtService,
            KafkaTemplate<String, String> kafkaTemplate,
            ExecutorService executorService,
            @Value("${downloader.batch-size:10}") int batchSize) {
        this.frontierClient = frontierClient;
        this.downloadService = downloadService;
        this.robotsTxtService = robotsTxtService;
        this.kafkaTemplate = kafkaTemplate;
        this.executorService = executorService;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${downloader.poll-interval-ms:2000}")
    public void pollAndDownload() {
        List<String> urls = frontierClient.fetchUrls(batchSize);

        for (String url : urls) {
            executorService.submit(() -> processUrl(url));
        }
    }

    private void processUrl(String url) {
        try {
            if (!robotsTxtService.isAllowed(url)) {
                log.debug("Blocked by robots.txt: {}", url);
                return;
            }

            downloadService.download(url).ifPresent(result -> {
                String json = "{\"url\":\"%s\",\"content\":%s}".formatted(
                        escapeJson(result.url()),
                        toJsonString(result.content()));
                kafkaTemplate.send("downloaded-pages", result.url(), json);
                log.debug("Downloaded and published: {}", result.url());
            });
        } catch (Exception e) {
            log.error("Error processing URL: {}", url, e);
        }
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String toJsonString(String s) {
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }
}
