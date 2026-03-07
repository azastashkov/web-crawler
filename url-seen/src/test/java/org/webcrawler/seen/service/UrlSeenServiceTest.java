package org.webcrawler.seen.service;

import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;
import org.webcrawler.seen.model.SeenUrl;
import org.webcrawler.seen.repository.SeenUrlRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("UnstableApiUsage")
class UrlSeenServiceTest {

    @Mock
    private SeenUrlRepository repository;

    private UrlSeenService service;
    private BloomFilter<String> bloomFilter;

    @BeforeEach
    void setUp() {
        bloomFilter = BloomFilter.create(Funnels.stringFunnel(StandardCharsets.UTF_8), 1000, 0.01);
        service = new UrlSeenService(bloomFilter, repository, new SimpleMeterRegistry());
    }

    @Test
    void shouldReportNewUrlAsNew() {
        assertThat(service.isNewUrl("https://example.com/new-page")).isTrue();
    }

    @Test
    void shouldDetectSeenUrlViaBloomFilterAndDb() {
        // Mark URL as seen
        when(repository.save(any(SeenUrl.class))).thenAnswer(inv -> inv.getArgument(0));
        service.markAsSeen("https://example.com/page");

        // Now it's in bloom filter, and we need DB to confirm
        when(repository.existsByUrlHash(anyString())).thenReturn(true);

        assertThat(service.isNewUrl("https://example.com/page")).isFalse();
    }

    @Test
    void shouldSaveToDbWhenMarkingAsSeen() {
        when(repository.save(any(SeenUrl.class))).thenAnswer(inv -> inv.getArgument(0));

        service.markAsSeen("https://example.com/page");

        ArgumentCaptor<SeenUrl> captor = ArgumentCaptor.forClass(SeenUrl.class);
        verify(repository).save(captor.capture());

        SeenUrl saved = captor.getValue();
        assertThat(saved.getUrl()).isEqualTo("https://example.com/page");
        assertThat(saved.getUrlHash()).isNotEmpty();
        assertThat(saved.getHost()).isEqualTo("example.com");
    }

    @Test
    void shouldHandleDuplicateSaveGracefully() {
        when(repository.save(any(SeenUrl.class))).thenThrow(new RuntimeException("duplicate key"));

        // Should not throw
        service.markAsSeen("https://example.com/page");
    }

    @Test
    void shouldCheckDbWhenBloomFilterMightContain() {
        // First mark a URL as seen so bloom filter contains its hash
        when(repository.save(any(SeenUrl.class))).thenAnswer(inv -> inv.getArgument(0));
        service.markAsSeen("https://example.com/page");

        // A different URL might trigger a bloom filter false positive
        // For this test, check the same URL but pretend DB says no (simulating corruption)
        when(repository.existsByUrlHash(anyString())).thenReturn(false);

        // Bloom filter says "might contain", DB says no -> treat as new
        assertThat(service.isNewUrl("https://example.com/page")).isTrue();
    }

    @Test
    void shouldGenerateConsistentHashes() {
        when(repository.save(any(SeenUrl.class))).thenAnswer(inv -> inv.getArgument(0));

        service.markAsSeen("https://example.com/page");
        service.markAsSeen("https://example.com/page");

        // Both saves should have the same hash
        ArgumentCaptor<SeenUrl> captor = ArgumentCaptor.forClass(SeenUrl.class);
        verify(repository, times(2)).save(captor.capture());

        assertThat(captor.getAllValues().get(0).getUrlHash())
                .isEqualTo(captor.getAllValues().get(1).getUrlHash());
    }
}
