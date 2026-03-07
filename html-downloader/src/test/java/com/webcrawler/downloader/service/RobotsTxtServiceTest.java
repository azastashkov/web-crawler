package com.webcrawler.downloader.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RobotsTxtServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void shouldBlockDisallowedPaths() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                User-agent: *
                Disallow: /private/
                Disallow: /admin/
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        var service = new RobotsTxtService(httpClient, "WebCrawlerBot/1.0");

        assertThat(service.isAllowed("https://example.com/private/page")).isFalse();
        assertThat(service.isAllowed("https://example.com/admin/settings")).isFalse();
        assertThat(service.isAllowed("https://example.com/public/page")).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldAllowWhenRobotsTxtNotFound() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(404);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        var service = new RobotsTxtService(httpClient, "WebCrawlerBot/1.0");

        assertThat(service.isAllowed("https://example.com/anything")).isTrue();
    }

    @Test
    void shouldAllowOnConnectionError() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        when(httpClient.send(any(), any())).thenThrow(new RuntimeException("connection refused"));

        var service = new RobotsTxtService(httpClient, "WebCrawlerBot/1.0");

        assertThat(service.isAllowed("https://example.com/page")).isTrue();
    }
}
