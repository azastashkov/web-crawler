package org.webcrawler.seed.controller;

import org.webcrawler.seed.dto.SeedUrlRequest;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SeedUrlControllerTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private SeedUrlController controller;

    @BeforeEach
    void setUp() {
        lenient().when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(new CompletableFuture<>());
        controller = new SeedUrlController(kafkaTemplate, new SimpleMeterRegistry());
    }

    @Test
    void shouldAcceptValidUrls() {
        var request = new SeedUrlRequest(List.of(
                "https://example.com",
                "http://example.org/page"
        ));

        var response = controller.submitSeeds(request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accepted()).isEqualTo(2);
        verify(kafkaTemplate, times(2)).send(eq("seed-urls"), anyString(), anyString());
    }

    @Test
    void shouldRejectInvalidUrls() {
        var request = new SeedUrlRequest(List.of(
                "not-a-url",
                "ftp://example.com",
                ""
        ));

        var response = controller.submitSeeds(request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accepted()).isEqualTo(0);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void shouldHandleMixedUrls() {
        var request = new SeedUrlRequest(List.of(
                "https://valid.com",
                "invalid",
                "https://also-valid.org/path"
        ));

        var response = controller.submitSeeds(request);

        assertThat(response.getBody().accepted()).isEqualTo(2);
    }

    @Test
    void shouldRejectEmptyRequest() {
        var request = new SeedUrlRequest(List.of());

        var response = controller.submitSeeds(request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void shouldRejectNullUrls() {
        var request = new SeedUrlRequest(null);

        var response = controller.submitSeeds(request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void shouldSendToKafkaWithHostAsKey() {
        var request = new SeedUrlRequest(List.of("https://example.com/page1"));

        controller.submitSeeds(request);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(eq("seed-urls"), keyCaptor.capture(), eq("https://example.com/page1"));
        assertThat(keyCaptor.getValue()).isEqualTo("example.com");
    }
}
