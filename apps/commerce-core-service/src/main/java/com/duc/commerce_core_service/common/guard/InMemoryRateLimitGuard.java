package com.duc.commerce_core_service.common.guard;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryRateLimitGuard {

    private final Clock clock;
    private final Map<String, Deque<Instant>> windows = new ConcurrentHashMap<>();

    public InMemoryRateLimitGuard(Clock clock) {
        this.clock = clock;
    }

    public void check(String namespace, String key, int maxRequests, Duration window) {
        if (key == null || key.isBlank()) {
            return;
        }

        String bucketKey = namespace + ":" + key;
        Instant cutoff = Instant.now(clock).minus(window);
        Deque<Instant> timestamps = windows.computeIfAbsent(bucketKey, ignored -> new ArrayDeque<>());

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.removeFirst();
            }

            if (timestamps.size() >= maxRequests) {
                throw new BusinessException(ErrorCode.RATE_LIMIT_EXCEEDED, "Rate limit exceeded");
            }

            timestamps.addLast(Instant.now(clock));
        }
    }
}
