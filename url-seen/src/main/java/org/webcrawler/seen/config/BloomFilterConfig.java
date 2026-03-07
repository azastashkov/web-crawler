package org.webcrawler.seen.config;

import com.google.common.hash.BloomFilter;
import com.google.common.hash.Funnels;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.nio.charset.StandardCharsets;

@Configuration
public class BloomFilterConfig {

    @Bean
    @SuppressWarnings("UnstableApiUsage")
    public BloomFilter<String> urlBloomFilter(
            @Value("${bloom-filter.expected-insertions:10000000}") int expectedInsertions,
            @Value("${bloom-filter.false-positive-rate:0.01}") double falsePositiveRate) {
        return BloomFilter.create(
                Funnels.stringFunnel(StandardCharsets.UTF_8),
                expectedInsertions,
                falsePositiveRate);
    }

    @Bean
    public NewTopic filteredUrlsTopic() {
        return TopicBuilder.name("filtered-urls")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
