package org.webcrawler.downloader.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RobotsTxtService {

    private static final Logger log = LoggerFactory.getLogger(RobotsTxtService.class);
    private static final long CACHE_EXPIRY_MS = 3600_000; // 1 hour

    private final ConcurrentHashMap<String, RobotsRules> cache = new ConcurrentHashMap<>();
    private final HttpClient httpClient;
    private final String userAgent;

    record RobotsRules(List<String> disallowedPaths, long fetchedAt) {}

    public RobotsTxtService(HttpClient httpClient,
                            @Value("${downloader.user-agent:WebCrawlerBot/1.0}") String userAgent) {
        this.httpClient = httpClient;
        this.userAgent = userAgent;
    }

    public boolean isAllowed(String url) {
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            if (host == null) return false;

            RobotsRules rules = cache.get(host);
            if (rules == null || System.currentTimeMillis() - rules.fetchedAt() > CACHE_EXPIRY_MS) {
                rules = fetchRobotsTxt(uri.getScheme(), host);
                cache.put(host, rules);
            }

            String path = uri.getPath();
            if (path == null || path.isEmpty()) path = "/";

            for (String disallowed : rules.disallowedPaths()) {
                if (path.startsWith(disallowed)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.debug("Error checking robots.txt for URL: {}", url, e);
            return true; // Allow on error
        }
    }

    private RobotsRules fetchRobotsTxt(String scheme, String host) {
        List<String> disallowed = new ArrayList<>();
        try {
            String robotsUrl = scheme + "://" + host + "/robots.txt";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(robotsUrl))
                    .header("User-Agent", userAgent)
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                boolean relevantAgent = false;
                for (String line : response.body().lines().toList()) {
                    line = line.trim();
                    if (line.startsWith("#") || line.isEmpty()) continue;

                    if (line.toLowerCase().startsWith("user-agent:")) {
                        String agent = line.substring(11).trim();
                        relevantAgent = "*".equals(agent) || agent.toLowerCase().contains("webcrawlerbot");
                    } else if (relevantAgent && line.toLowerCase().startsWith("disallow:")) {
                        String path = line.substring(9).trim();
                        if (!path.isEmpty()) {
                            disallowed.add(path);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Failed to fetch robots.txt for host: {}", host, e);
        }
        return new RobotsRules(disallowed, System.currentTimeMillis());
    }
}
