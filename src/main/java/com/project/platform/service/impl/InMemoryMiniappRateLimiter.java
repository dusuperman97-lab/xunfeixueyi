package com.project.platform.service.impl;

import com.project.platform.exception.CustomException;
import com.project.platform.service.miniapp.MiniappRateLimiter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InMemoryMiniappRateLimiter implements MiniappRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);
    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    @Override
    public void check(String action, String key) {
        String bucketKey = safe(action) + ":" + safe(key);
        int limit = limitFor(action);
        Instant now = Instant.now();
        Deque<Instant> bucket = attempts.computeIfAbsent(bucketKey, ignored -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && bucket.peekFirst().plus(WINDOW).isBefore(now)) {
                bucket.removeFirst();
            }
            if (bucket.size() >= limit) {
                throw new CustomException(HttpStatus.TOO_MANY_REQUESTS, "操作过于频繁，请稍后再试");
            }
            bucket.addLast(now);
        }
    }

    private int limitFor(String action) {
        String normalized = safe(action).toUpperCase();
        if (normalized.contains("LOGIN") || normalized.contains("BIND")) {
            return 20;
        }
        if (normalized.contains("AI") || normalized.contains("DIGITAL_HUMAN")) {
            return 60;
        }
        return 120;
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim();
    }
}
