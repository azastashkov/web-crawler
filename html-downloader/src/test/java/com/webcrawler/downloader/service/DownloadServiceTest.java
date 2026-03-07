package com.webcrawler.downloader.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DownloadServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void shouldReturnContentOnSuccess() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("<html>Hello</html>");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        var service = new DownloadService(httpClient, new SimpleMeterRegistry(), "TestBot/1.0", 5000);

        Optional<DownloadService.DownloadResult> result = service.download("https://example.com");

        assertThat(result).isPresent();
        assertThat(result.get().content()).isEqualTo("<html>Hello</html>");
        assertThat(result.get().statusCode()).isEqualTo(200);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldReturnEmptyOnError() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(404);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(response);

        var service = new DownloadService(httpClient, new SimpleMeterRegistry(), "TestBot/1.0", 5000);

        Optional<DownloadService.DownloadResult> result = service.download("https://example.com/notfound");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnEmptyOnException() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        when(httpClient.send(any(), any())).thenThrow(new RuntimeException("timeout"));

        var service = new DownloadService(httpClient, new SimpleMeterRegistry(), "TestBot/1.0", 5000);

        Optional<DownloadService.DownloadResult> result = service.download("https://example.com");

        assertThat(result).isEmpty();
    }
}
