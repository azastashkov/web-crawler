package com.webcrawler.filter.service;

import com.webcrawler.filter.config.FilterConfig;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
public class UrlFilterService {

    private final FilterConfig config;
    private final Counter filteredCounter;
    private final Counter passedCounter;

    public UrlFilterService(FilterConfig config, MeterRegistry registry) {
        this.config = config;
        this.filteredCounter = Counter.builder("crawler.urls.filtered")
                .description("URLs filtered out")
                .register(registry);
        this.passedCounter = Counter.builder("crawler.urls.passed")
                .description("URLs that passed filter")
                .register(registry);
    }

    public boolean isValid(String url) {
        if (url == null || url.isBlank()) {
            filteredCounter.increment();
            return false;
        }

        if (url.length() > config.getMaxUrlLength()) {
            filteredCounter.increment();
            return false;
        }

        // Try to construct a full URL for validation
        String fullUrl = url.startsWith("http") ? url : "https://" + url;
        try {
            URI uri = URI.create(fullUrl);
            String host = uri.getHost();
            if (host == null) {
                filteredCounter.increment();
                return false;
            }

            // Check blocked domains
            for (String blocked : config.getBlockedDomains()) {
                if (host.equalsIgnoreCase(blocked)) {
                    filteredCounter.increment();
                    return false;
                }
            }

            // Check blocked extensions
            String path = uri.getPath();
            if (path != null) {
                String lowerPath = path.toLowerCase();
                for (String ext : config.getBlockedExtensions()) {
                    if (lowerPath.endsWith(ext)) {
                        filteredCounter.increment();
                        return false;
                    }
                }

                // Check path depth
                long depth = path.chars().filter(c -> c == '/').count();
                if (depth > config.getMaxPathDepth()) {
                    filteredCounter.increment();
                    return false;
                }
            }
        } catch (Exception e) {
            filteredCounter.increment();
            return false;
        }

        passedCounter.increment();
        return true;
    }
}
