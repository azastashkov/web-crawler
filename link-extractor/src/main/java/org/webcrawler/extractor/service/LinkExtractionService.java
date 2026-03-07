package org.webcrawler.extractor.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Service
public class LinkExtractionService {

    private static final Logger log = LoggerFactory.getLogger(LinkExtractionService.class);
    private final Counter linksExtractedCounter;

    public LinkExtractionService(MeterRegistry registry) {
        this.linksExtractedCounter = Counter.builder("crawler.links.extracted")
                .description("Total links extracted")
                .register(registry);
    }

    public List<String> extractLinks(String html, String sourceUrl) {
        List<String> links = new ArrayList<>();
        try {
            Document doc = Jsoup.parse(html, sourceUrl);
            for (Element anchor : doc.select("a[href]")) {
                String href = anchor.absUrl("href");
                if (href.isEmpty()) continue;

                String formatted = formatLink(href);
                if (formatted != null) {
                    links.add(formatted);
                    linksExtractedCounter.increment();
                }
            }
        } catch (Exception e) {
            log.debug("Failed to extract links from source: {}", sourceUrl, e);
        }
        return links;
    }

    private String formatLink(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (!"http".equals(scheme) && !"https".equals(scheme)) return null;

            String host = uri.getHost();
            if (host == null) return null;

            // Strip www. prefix
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }

            String path = uri.getPath();
            if (path == null || path.isEmpty()) path = "/";

            // Strip trailing slash (except for root)
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }

            return host + path;
        } catch (Exception e) {
            return null;
        }
    }
}
