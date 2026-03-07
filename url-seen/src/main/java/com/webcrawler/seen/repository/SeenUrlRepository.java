package com.webcrawler.seen.repository;

import com.webcrawler.seen.model.SeenUrl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SeenUrlRepository extends JpaRepository<SeenUrl, Long> {

    boolean existsByUrlHash(String urlHash);
}
