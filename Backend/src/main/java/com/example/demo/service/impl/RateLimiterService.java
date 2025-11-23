package com.example.demo.service.impl;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimiterService {

    private final Map<String, Window> tenantWindows = new ConcurrentHashMap<>();
    private static final int LIMIT = 10;
    private static final long WINDOW_MS = 10000;

    public boolean allow(String tenantId) {
        long now = Instant.now().toEpochMilli();

        tenantWindows.putIfAbsent(tenantId, new Window(0, now));

        Window w = tenantWindows.get(tenantId);

        synchronized (w) {
            if (now - w.windowStart >= WINDOW_MS) {
                // reset window
                w.windowStart = now;
                w.count = 0;
            }

            if (w.count < LIMIT) {
                w.count++;
                return true;
            }

            return false;
        }
    }

    private static class Window {
        int count;
        long windowStart;

        Window(int count, long windowStart) {
            this.count = count;
            this.windowStart = windowStart;
        }
    }
}
