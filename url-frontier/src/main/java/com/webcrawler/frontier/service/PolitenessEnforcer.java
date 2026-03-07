package com.webcrawler.frontier.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class PolitenessEnforcer {

    private final ConcurrentHashMap<String, Long> lastAccessTime = new ConcurrentHashMap<>();
    private final long politenessDelayMs;

    public PolitenessEnforcer(@Value("${frontier.politeness-delay-ms:1000}") long politenessDelayMs) {
        this.politenessDelayMs = politenessDelayMs;
    }

    public boolean canAccess(String host) {
        Long lastAccess = lastAccessTime.get(host);
        if (lastAccess == null) return true;
        return System.currentTimeMillis() - lastAccess >= politenessDelayMs;
    }

    public void recordAccess(String host) {
        lastAccessTime.put(host, System.currentTimeMillis());
    }
}
