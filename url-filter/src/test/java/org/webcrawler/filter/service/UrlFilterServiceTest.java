package org.webcrawler.filter.service;

import org.webcrawler.filter.config.FilterConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UrlFilterServiceTest {

    private UrlFilterService service;

    @BeforeEach
    void setUp() {
        var config = new FilterConfig();
        config.setBlockedExtensions(List.of(".jpg", ".png", ".pdf", ".css", ".js"));
        config.setBlockedDomains(List.of("localhost", "127.0.0.1"));
        config.setMaxUrlLength(2048);
        config.setMaxPathDepth(15);
        service = new UrlFilterService(config, new SimpleMeterRegistry());
    }

    @Test
    void shouldAcceptValidUrl() {
        assertThat(service.isValid("example.com/page1")).isTrue();
    }

    @Test
    void shouldAcceptFullUrl() {
        assertThat(service.isValid("https://example.com/page1")).isTrue();
    }

    @Test
    void shouldRejectBlankUrl() {
        assertThat(service.isValid("")).isFalse();
        assertThat(service.isValid(null)).isFalse();
        assertThat(service.isValid("  ")).isFalse();
    }

    @Test
    void shouldRejectBlockedExtensions() {
        assertThat(service.isValid("example.com/image.jpg")).isFalse();
        assertThat(service.isValid("example.com/style.css")).isFalse();
        assertThat(service.isValid("example.com/doc.pdf")).isFalse();
    }

    @Test
    void shouldRejectBlockedDomains() {
        assertThat(service.isValid("localhost/page")).isFalse();
        assertThat(service.isValid("127.0.0.1/page")).isFalse();
    }

    @Test
    void shouldRejectTooLongUrls() {
        String longUrl = "example.com/" + "a".repeat(2048);
        assertThat(service.isValid(longUrl)).isFalse();
    }

    @Test
    void shouldRejectTooDeepPaths() {
        StringBuilder deepPath = new StringBuilder("example.com");
        for (int i = 0; i < 20; i++) {
            deepPath.append("/level").append(i);
        }
        assertThat(service.isValid(deepPath.toString())).isFalse();
    }

    @Test
    void shouldAcceptNormalDepthPaths() {
        assertThat(service.isValid("example.com/a/b/c/d")).isTrue();
    }
}
