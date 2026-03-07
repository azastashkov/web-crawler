package org.webcrawler.filter.config;

import lombok.Getter;
import lombok.Setter;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "filter")
@Getter
@Setter
public class FilterConfig {

    private List<String> blockedExtensions = List.of();
    private List<String> blockedDomains = List.of();
    private int maxUrlLength = 2048;
    private int maxPathDepth = 15;

    @Bean
    public NewTopic validUrlsTopic() {
        return TopicBuilder.name("valid-urls")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
