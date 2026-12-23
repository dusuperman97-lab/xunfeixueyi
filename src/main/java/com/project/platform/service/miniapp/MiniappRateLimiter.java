package com.project.platform.service.miniapp;

public interface MiniappRateLimiter {
    void check(String action, String key);
}
