package org.webcrawler.downloader.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

@Service
public class DownloadService {

    private static final Logger log = LoggerFactory.getLogger(DownloadService.class);

    public record DownloadResult(String url, String content, int statusCode, long downloadedAt) {}

    private final HttpClient httpClient;
    private final String userAgent;
    private final int timeoutMs;
    private final Counter downloadCounter;
    private final Counter errorCounter;
    private final Timer downloadTimer;

    public DownloadService(
            HttpClient httpClient,
            MeterRegistry registry,
            @Value("${downloader.user-agent:WebCrawlerBot/1.0}") String userAgent,
            @Value("${downloader.timeout-ms:10000}") int timeoutMs) {
        this.httpClient = httpClient;
        this.userAgent = userAgent;
        this.timeoutMs = timeoutMs;
        this.downloadCounter = Counter.builder("crawler.downloads")
                .description("Total pages downloaded")
                .register(registry);
        this.errorCounter = Counter.builder("crawler.download.errors")
                .description("Download errors")
                .register(registry);
        this.downloadTimer = Timer.builder("crawler.download.duration")
                .description("Download duration")
                .register(registry);
    }

    public Optional<DownloadResult> download(String url) {
        return downloadTimer.record(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", userAgent)
                        .timeout(Duration.ofMillis(timeoutMs))
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                downloadCounter.increment();

                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return Optional.of(new DownloadResult(
                            url, response.body(), response.statusCode(), System.currentTimeMillis()));
                } else {
                    log.debug("Non-2xx response {} for URL: {}", response.statusCode(), url);
                    errorCounter.increment();
                    return Optional.<DownloadResult>empty();
                }
            } catch (Exception e) {
                log.debug("Failed to download URL: {}", url, e);
                errorCounter.increment();
                return Optional.<DownloadResult>empty();
            }
        });
    }
}
