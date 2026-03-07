package org.webcrawler.frontier.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic seedUrlsTopic() {
        return TopicBuilder.name("seed-urls")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic filteredUrlsTopic() {
        return TopicBuilder.name("filtered-urls")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
