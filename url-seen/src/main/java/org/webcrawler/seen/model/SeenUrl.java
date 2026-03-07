package org.webcrawler.seen.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "seen_urls")
public class SeenUrl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 2048)
    private String url;

    @Column(name = "url_hash", nullable = false, length = 64)
    private String urlHash;

    @Column(name = "first_seen_at", nullable = false)
    private LocalDateTime firstSeenAt;

    @Column(nullable = false)
    private String host;

    public SeenUrl() {}

    public SeenUrl(String url, String urlHash, String host) {
        this.url = url;
        this.urlHash = urlHash;
        this.host = host;
        this.firstSeenAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUrl() { return url; }
    public String getUrlHash() { return urlHash; }
    public LocalDateTime getFirstSeenAt() { return firstSeenAt; }
    public String getHost() { return host; }
}
