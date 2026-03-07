# Distributed Web Crawler

A distributed web crawler built with Java 21, Spring Boot 3.2, and Apache Kafka. The system is designed for horizontal scalability, politeness enforcement, and deduplication.

## Architecture

The crawler consists of 6 microservices communicating via Kafka topics:

```
Seed URLs Controller --> [seed-urls] --> URL Frontier --> (REST) --> HTML Downloader(s)
                                              ^                           |
                                              |                    [downloaded-pages]
                                              |                           |
                                       [filtered-urls]             Link Extractor(s)
                                              |                           |
                                          URL Seen              [extracted-links]
                                              |                           |
                                        [valid-urls] <------- URL Filter
```

### Components

| Service | Port | Description |
|---------|------|-------------|
| **Seed URL Controller** | 8080 | REST API to submit seed URLs |
| **URL Frontier** | 8081 | URL queue with politeness enforcement and disk-backed durability |
| **HTML Downloader** (x3) | 8082 | Downloads web pages using virtual threads, respects robots.txt |
| **Link Extractor** (x2) | 8083 | Extracts links from downloaded HTML using Jsoup |
| **URL Filter** | 8084 | Filters out invalid URLs, binary files, blocked domains |
| **URL Seen** | 8085 | Bloom filter + PostgreSQL deduplication |

### Infrastructure

| Service | Port | Description |
|---------|------|-------------|
| Kafka | 9092 | Message broker |
| Zookeeper | 2181 | Kafka coordination |
| PostgreSQL | 5432 | URL deduplication storage |
| Prometheus | 9090 | Metrics collection |
| Grafana | 3000 | Metrics dashboards |

## Prerequisites

- Docker and Docker Compose
- (Optional) Java 21 and Gradle 8.6 for local development

## Quick Start

### 1. Start all services

```bash
docker-compose up -d
```

Wait for all services to become healthy (~60 seconds):

```bash
docker-compose ps
```

### 2. Submit seed URLs

```bash
curl -X POST http://localhost:8080/api/v1/seeds \
  -H "Content-Type: application/json" \
  -d '{
    "urls": [
      "https://en.wikipedia.org/wiki/Web_crawler",
      "https://news.ycombinator.com",
      "https://example.com"
    ]
  }'
```

Response:
```json
{
  "accepted": 3,
  "message": "3 seed URLs accepted"
}
```

### 3. Check frontier status

```bash
curl http://localhost:8081/api/v1/frontier/stats
```

### 4. Monitor the crawl

Open Grafana at [http://localhost:3000](http://localhost:3000) (admin/admin) to view:
- URLs enqueued and dequeued rates
- Download throughput and error rates
- Link extraction rates
- Bloom filter hit rates
- JVM memory usage per service

Prometheus is available at [http://localhost:9090](http://localhost:9090).

## API Reference

### Seed URL Controller (port 8080)

#### Submit seed URLs
```
POST /api/v1/seeds
Content-Type: application/json

{
  "urls": ["https://example.com", "https://example.org"]
}
```

#### Get status
```
GET /api/v1/seeds/status
```

### URL Frontier (port 8081)

#### Get next URLs to crawl
```
GET /api/v1/frontier/next?count=10
```

#### Get queue statistics
```
GET /api/v1/frontier/stats
```

### Link Extractor (port 8083)

#### Get processing statistics
```
GET /api/v1/extractor/stats
```

## Configuration

### HTML Downloader

| Environment Variable | Default | Description |
|---------------------|---------|-------------|
| `DOWNLOADER_INSTANCE_ID` | 0 | Instance ID for URL partitioning |
| `DOWNLOADER_TOTAL_INSTANCES` | 3 | Total number of downloader instances |
| `DOWNLOADER_THREAD_COUNT` | 5 | Download threads per instance |

### URL Frontier

| Environment Variable | Default | Description |
|---------------------|---------|-------------|
| `FRONTIER_STORAGE_PATH` | /data/frontier | Disk storage path |

### URL Filter

Configurable in `url-filter/src/main/resources/application.yml`:
- Blocked file extensions (images, videos, archives)
- Blocked domains
- Maximum URL length
- Maximum path depth

## Scaling

### Add more HTML Downloaders

Add a new service in `docker-compose.yml`:

```yaml
html-downloader-4:
  build:
    context: .
    dockerfile: html-downloader/Dockerfile
  environment:
    DOWNLOADER_INSTANCE_ID: 3
    DOWNLOADER_TOTAL_INSTANCES: 4  # Update all instances
    KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    FRONTIER_URL: http://url-frontier:8081
```

Remember to update `DOWNLOADER_TOTAL_INSTANCES` on all downloader instances.

### Add more Link Extractors

Link extractors use Kafka consumer groups, so adding more instances automatically distributes the load:

```yaml
link-extractor-3:
  build:
    context: .
    dockerfile: link-extractor/Dockerfile
  environment:
    KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    SERVER_PORT: 8083
```

## Development

### Build all services locally

```bash
./gradlew build
```

### Build a specific service

```bash
./gradlew :seed-url-controller:bootJar
```

### Run a specific service locally

```bash
./gradlew :seed-url-controller:bootRun
```

## Monitoring

### Prometheus metrics

Each service exposes metrics at `/actuator/prometheus`:

```bash
curl http://localhost:8080/actuator/prometheus
```

Key metrics:
- `crawler_seeds_accepted_total` - Total seed URLs accepted
- `crawler_frontier_queue_size` - Current frontier queue size
- `crawler_downloads_total` - Total pages downloaded
- `crawler_download_errors_total` - Download errors
- `crawler_links_extracted_total` - Links extracted
- `crawler_urls_filtered_total` - URLs filtered out
- `crawler_bloom_filter_hits_total` - Bloom filter duplicate hits
- `crawler_new_urls_total` - New unique URLs found

## Architecture Diagram

See `docs/architecture.drawio` for the full component diagram (open with [draw.io](https://app.diagrams.net/)).

## License

MIT
