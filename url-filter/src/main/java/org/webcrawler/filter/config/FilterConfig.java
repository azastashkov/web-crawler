package org.webcrawler.filter.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "filter")
public class FilterConfig {

    private List<String> blockedExtensions = List.of();
    private List<String> blockedDomains = List.of();
    private int maxUrlLength = 2048;
    private int maxPathDepth = 15;

    public List<String> getBlockedExtensions() { return blockedExtensions; }
    public void setBlockedExtensions(List<String> blockedExtensions) { this.blockedExtensions = blockedExtensions; }
    public List<String> getBlockedDomains() { return blockedDomains; }
    public void setBlockedDomains(List<String> blockedDomains) { this.blockedDomains = blockedDomains; }
    public int getMaxUrlLength() { return maxUrlLength; }
    public void setMaxUrlLength(int maxUrlLength) { this.maxUrlLength = maxUrlLength; }
    public int getMaxPathDepth() { return maxPathDepth; }
    public void setMaxPathDepth(int maxPathDepth) { this.maxPathDepth = maxPathDepth; }

    @Bean
    public NewTopic validUrlsTopic() {
        return TopicBuilder.name("valid-urls")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
