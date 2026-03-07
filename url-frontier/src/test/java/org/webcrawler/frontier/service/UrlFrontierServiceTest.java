package org.webcrawler.frontier.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UrlFrontierServiceTest {

    private UrlFrontierService service;
    private PolitenessEnforcer politenessEnforcer;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        var storage = new FrontierStorage(tempDir.toString());
        storage.init();
        politenessEnforcer = new PolitenessEnforcer(0); // No delay for tests
        service = new UrlFrontierService(storage, politenessEnforcer, new SimpleMeterRegistry(), 1000);
    }

    @Test
    void shouldEnqueueAndDequeue() {
        service.enqueue("https://example.com/page1");
        service.enqueue("https://example.com/page2");

        List<String> urls = service.dequeue(5);

        assertThat(urls).containsExactly(
                "https://example.com/page1",
                "https://example.com/page2"
        );
    }

    @Test
    void shouldDequeueUpToRequestedCount() {
        service.enqueue("https://example.com/page1");
        service.enqueue("https://example.com/page2");
        service.enqueue("https://example.com/page3");

        List<String> urls = service.dequeue(2);

        assertThat(urls).hasSize(2);
    }

    @Test
    void shouldReturnEmptyWhenQueueIsEmpty() {
        List<String> urls = service.dequeue(5);

        assertThat(urls).isEmpty();
    }

    @Test
    void shouldTrackQueueSize() {
        assertThat(service.getQueueSize()).isEqualTo(0);

        service.enqueue("https://example.com/page1");
        assertThat(service.getQueueSize()).isEqualTo(1);

        service.dequeue(1);
        assertThat(service.getQueueSize()).isEqualTo(0);
    }

    @Test
    void shouldHandleInvalidUrls() {
        // URI.create("https://not-a-url-at-all") is valid (host = "not-a-url-at-all")
        // Only truly unparseable URLs should fail
        service.enqueue("://");

        assertThat(service.getQueueSize()).isEqualTo(0);
    }

    @Test
    void shouldEnqueueUrlsWithoutScheme() {
        service.enqueue("example.com/page1");

        List<String> urls = service.dequeue(1);
        assertThat(urls).hasSize(1);
    }
}
