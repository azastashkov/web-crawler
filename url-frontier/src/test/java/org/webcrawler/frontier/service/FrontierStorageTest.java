package org.webcrawler.frontier.service;

import org.webcrawler.frontier.model.CrawlUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrontierStorageTest {

    private FrontierStorage storage;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        storage = new FrontierStorage(tempDir.toString());
        storage.init();
    }

    @Test
    void shouldWriteAndReadUrls() {
        var urls = List.of(
                new CrawlUrl("https://example.com/page1", "example.com", System.currentTimeMillis()),
                new CrawlUrl("https://example.com/page2", "example.com", System.currentTimeMillis())
        );

        storage.write(urls);
        List<String> result = storage.read("example.com", 10);

        assertThat(result).containsExactly(
                "https://example.com/page1",
                "https://example.com/page2"
        );
    }

    @Test
    void shouldReadPartialAndLeaveRest() {
        var urls = List.of(
                new CrawlUrl("https://example.com/1", "example.com", System.currentTimeMillis()),
                new CrawlUrl("https://example.com/2", "example.com", System.currentTimeMillis()),
                new CrawlUrl("https://example.com/3", "example.com", System.currentTimeMillis())
        );

        storage.write(urls);
        List<String> first = storage.read("example.com", 2);
        List<String> rest = storage.read("example.com", 10);

        assertThat(first).hasSize(2);
        assertThat(rest).containsExactly("https://example.com/3");
    }

    @Test
    void shouldReturnEmptyForUnknownHost() {
        List<String> result = storage.read("unknown.com", 10);

        assertThat(result).isEmpty();
    }

    @Test
    void shouldListStoredHosts() {
        storage.write(List.of(
                new CrawlUrl("https://a.com/1", "a.com", System.currentTimeMillis()),
                new CrawlUrl("https://b.com/1", "b.com", System.currentTimeMillis())
        ));

        List<String> hosts = storage.getStoredHosts();

        assertThat(hosts).containsExactlyInAnyOrder("a.com", "b.com");
    }
}
