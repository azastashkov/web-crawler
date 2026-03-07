package com.webcrawler.frontier.service;

import com.webcrawler.frontier.model.CrawlUrl;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class UrlFrontierService {

    private static final Logger log = LoggerFactory.getLogger(UrlFrontierService.class);

    private final ConcurrentLinkedQueue<CrawlUrl> buffer = new ConcurrentLinkedQueue<>();
    private final AtomicInteger bufferSize = new AtomicInteger(0);
    private final FrontierStorage storage;
    private final PolitenessEnforcer politenessEnforcer;
    private final Counter enqueueCounter;
    private final Counter dequeueCounter;
    private final int maxBufferSize;

    public UrlFrontierService(
            FrontierStorage storage,
            PolitenessEnforcer politenessEnforcer,
            MeterRegistry registry,
            @Value("${frontier.buffer-size:1000}") int maxBufferSize) {
        this.storage = storage;
        this.politenessEnforcer = politenessEnforcer;
        this.maxBufferSize = maxBufferSize;
        this.enqueueCounter = Counter.builder("crawler.frontier.enqueued")
                .description("URLs enqueued to frontier")
                .register(registry);
        this.dequeueCounter = Counter.builder("crawler.frontier.dequeued")
                .description("URLs dequeued from frontier")
                .register(registry);
        registry.gauge("crawler.frontier.queue.size", bufferSize);
    }

    @KafkaListener(topics = {"seed-urls", "filtered-urls"}, groupId = "url-frontier-group")
    public void onUrlReceived(String url) {
        enqueue(url);
    }

    public void enqueue(String url) {
        try {
            URI uri = URI.create(url.startsWith("http") ? url : "https://" + url);
            String host = uri.getHost();
            if (host == null) return;

            CrawlUrl crawlUrl = new CrawlUrl(url, host, System.currentTimeMillis());
            buffer.offer(crawlUrl);
            bufferSize.incrementAndGet();
            enqueueCounter.increment();
        } catch (Exception e) {
            log.debug("Failed to enqueue URL: {}", url, e);
        }
    }

    public List<String> dequeue(int count) {
        List<String> result = new ArrayList<>();

        // First try from in-memory buffer
        int attempts = 0;
        int maxAttempts = buffer.size();
        ConcurrentLinkedQueue<CrawlUrl> skipped = new ConcurrentLinkedQueue<>();

        while (result.size() < count && attempts < maxAttempts) {
            CrawlUrl crawlUrl = buffer.poll();
            if (crawlUrl == null) break;
            bufferSize.decrementAndGet();
            attempts++;

            if (politenessEnforcer.canAccess(crawlUrl.host())) {
                politenessEnforcer.recordAccess(crawlUrl.host());
                result.add(crawlUrl.url());
                dequeueCounter.increment();
            } else {
                skipped.offer(crawlUrl);
            }
        }

        // Put back skipped URLs
        for (CrawlUrl s : skipped) {
            buffer.offer(s);
            bufferSize.incrementAndGet();
        }

        // If not enough from buffer, try disk storage
        if (result.size() < count) {
            for (String host : storage.getStoredHosts()) {
                if (result.size() >= count) break;
                if (politenessEnforcer.canAccess(host)) {
                    List<String> diskUrls = storage.read(host, count - result.size());
                    if (!diskUrls.isEmpty()) {
                        politenessEnforcer.recordAccess(host);
                        result.addAll(diskUrls);
                        dequeueCounter.increment(diskUrls.size());
                    }
                }
            }
        }

        return result;
    }

    @Scheduled(fixedDelayString = "${frontier.flush-interval-ms:5000}")
    public void flushToDisk() {
        if (bufferSize.get() <= maxBufferSize) return;

        List<CrawlUrl> toFlush = new ArrayList<>();
        int excess = bufferSize.get() - maxBufferSize;
        for (int i = 0; i < excess; i++) {
            CrawlUrl url = buffer.poll();
            if (url == null) break;
            bufferSize.decrementAndGet();
            toFlush.add(url);
        }

        if (!toFlush.isEmpty()) {
            storage.write(toFlush);
            log.info("Flushed {} URLs to disk", toFlush.size());
        }
    }

    public int getQueueSize() {
        return bufferSize.get();
    }
}
