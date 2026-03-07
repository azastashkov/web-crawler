package com.webcrawler.seen.service;

import com.google.common.hash.BloomFilter;
import com.webcrawler.seen.model.SeenUrl;
import com.webcrawler.seen.repository.SeenUrlRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
@SuppressWarnings("UnstableApiUsage")
public class UrlSeenService {

    private static final Logger log = LoggerFactory.getLogger(UrlSeenService.class);

    private final BloomFilter<String> bloomFilter;
    private final SeenUrlRepository repository;
    private final Counter bloomHitCounter;
    private final Counter dbCheckCounter;
    private final Counter newUrlCounter;

    public UrlSeenService(BloomFilter<String> bloomFilter, SeenUrlRepository repository, MeterRegistry registry) {
        this.bloomFilter = bloomFilter;
        this.repository = repository;
        this.bloomHitCounter = Counter.builder("crawler.bloom.hits")
                .description("Bloom filter duplicate hits")
                .register(registry);
        this.dbCheckCounter = Counter.builder("crawler.db.checks")
                .description("Database checks performed")
                .register(registry);
        this.newUrlCounter = Counter.builder("crawler.new.urls")
                .description("New unique URLs found")
                .register(registry);
    }

    public boolean isNewUrl(String url) {
        String hash = sha256(url);

        // Check Bloom filter first (fast path)
        if (bloomFilter.mightContain(hash)) {
            // Might be a false positive, check DB
            dbCheckCounter.increment();
            if (repository.existsByUrlHash(hash)) {
                bloomHitCounter.increment();
                return false;
            }
        }

        return true;
    }

    public void markAsSeen(String url) {
        String hash = sha256(url);
        bloomFilter.put(hash);

        String host = extractHost(url);
        SeenUrl seenUrl = new SeenUrl(url, hash, host);

        try {
            repository.save(seenUrl);
            newUrlCounter.increment();
        } catch (Exception e) {
            // URL might already exist (race condition), that's ok
            log.debug("Failed to save URL (likely duplicate): {}", url, e);
        }
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private String extractHost(String url) {
        try {
            String fullUrl = url.startsWith("http") ? url : "https://" + url;
            URI uri = URI.create(fullUrl);
            return uri.getHost() != null ? uri.getHost() : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }
}
