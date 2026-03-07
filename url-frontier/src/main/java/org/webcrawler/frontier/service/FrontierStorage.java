package org.webcrawler.frontier.service;

import org.webcrawler.frontier.model.CrawlUrl;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

@Component
public class FrontierStorage {

    private static final Logger log = LoggerFactory.getLogger(FrontierStorage.class);
    private final Path storagePath;

    public FrontierStorage(@Value("${frontier.storage-path:/data/frontier}") String storagePath) {
        this.storagePath = Path.of(storagePath);
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(storagePath);
        } catch (IOException e) {
            log.error("Failed to create storage directory: {}", storagePath, e);
        }
    }

    public synchronized void write(List<CrawlUrl> urls) {
        for (CrawlUrl crawlUrl : urls) {
            Path hostFile = storagePath.resolve(sanitizeFilename(crawlUrl.host()) + ".txt");
            try (BufferedWriter writer = Files.newBufferedWriter(hostFile,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                writer.write(crawlUrl.url());
                writer.newLine();
            } catch (IOException e) {
                log.error("Failed to write URL to disk: {}", crawlUrl.url(), e);
            }
        }
    }

    public synchronized List<String> read(String host, int count) {
        Path hostFile = storagePath.resolve(sanitizeFilename(host) + ".txt");
        if (!Files.exists(hostFile)) return List.of();

        List<String> urls = new ArrayList<>();
        List<String> remaining = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(hostFile)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    if (urls.size() < count) {
                        urls.add(line.trim());
                    } else {
                        remaining.add(line.trim());
                    }
                }
            }
        } catch (IOException e) {
            log.error("Failed to read URLs from disk for host: {}", host, e);
            return List.of();
        }

        try (BufferedWriter writer = Files.newBufferedWriter(hostFile)) {
            for (String url : remaining) {
                writer.write(url);
                writer.newLine();
            }
        } catch (IOException e) {
            log.error("Failed to rewrite file for host: {}", host, e);
        }

        return urls;
    }

    public List<String> getStoredHosts() {
        List<String> hosts = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storagePath, "*.txt")) {
            for (Path path : stream) {
                String filename = path.getFileName().toString();
                hosts.add(filename.substring(0, filename.length() - 4));
            }
        } catch (IOException e) {
            log.error("Failed to list stored hosts", e);
        }
        return hosts;
    }

    private String sanitizeFilename(String host) {
        return host.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
