CREATE TABLE IF NOT EXISTS seen_urls (
    id BIGSERIAL PRIMARY KEY,
    url VARCHAR(2048) NOT NULL UNIQUE,
    url_hash VARCHAR(64) NOT NULL,
    first_seen_at TIMESTAMP NOT NULL DEFAULT NOW(),
    host VARCHAR(255) NOT NULL
);

CREATE INDEX idx_seen_urls_url_hash ON seen_urls(url_hash);
CREATE INDEX idx_seen_urls_host ON seen_urls(host);
