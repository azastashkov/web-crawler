package com.webcrawler.extractor.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LinkExtractionServiceTest {

    private LinkExtractionService service;

    @BeforeEach
    void setUp() {
        service = new LinkExtractionService(new SimpleMeterRegistry());
    }

    @Test
    void shouldExtractAbsoluteLinks() {
        String html = """
                <html><body>
                <a href="https://example.com/page1">Page 1</a>
                <a href="https://other.com/page2">Page 2</a>
                </body></html>
                """;

        List<String> links = service.extractLinks(html, "https://source.com");

        assertThat(links).containsExactlyInAnyOrder(
                "example.com/page1",
                "other.com/page2"
        );
    }

    @Test
    void shouldResolveRelativeLinks() {
        String html = """
                <html><body>
                <a href="/about">About</a>
                <a href="contact">Contact</a>
                </body></html>
                """;

        List<String> links = service.extractLinks(html, "https://example.com/home");

        assertThat(links).contains("example.com/about");
    }

    @Test
    void shouldStripWwwPrefix() {
        String html = """
                <html><body>
                <a href="https://www.example.com/page">Link</a>
                </body></html>
                """;

        List<String> links = service.extractLinks(html, "https://source.com");

        assertThat(links).contains("example.com/page");
    }

    @Test
    void shouldStripTrailingSlash() {
        String html = """
                <html><body>
                <a href="https://example.com/page/">Link</a>
                </body></html>
                """;

        List<String> links = service.extractLinks(html, "https://source.com");

        assertThat(links).contains("example.com/page");
    }

    @Test
    void shouldSkipNonHttpLinks() {
        String html = """
                <html><body>
                <a href="mailto:test@example.com">Email</a>
                <a href="javascript:void(0)">JS</a>
                <a href="ftp://files.com/file">FTP</a>
                </body></html>
                """;

        List<String> links = service.extractLinks(html, "https://source.com");

        assertThat(links).isEmpty();
    }

    @Test
    void shouldHandleEmptyHtml() {
        List<String> links = service.extractLinks("", "https://source.com");

        assertThat(links).isEmpty();
    }

    @Test
    void shouldHandleMalformedHtml() {
        String html = "<html><body><a href='https://example.com/page'>Link<br></body>";

        List<String> links = service.extractLinks(html, "https://source.com");

        assertThat(links).contains("example.com/page");
    }
}
