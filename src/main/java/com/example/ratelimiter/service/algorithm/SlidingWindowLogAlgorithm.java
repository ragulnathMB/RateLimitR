package com.example.ratelimiter.service.algorithm;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Sliding Window Log algorithm.
 *
 * Keeps a timestamp for every request in a rolling log. On each check,
 * timestamps older than (now - windowSeconds) are dropped, and the request
 * is allowed only if the remaining log size is below the limit. This gives
 * an exact, smooth rolling limit (no boundary burst issue like Fixed
 * Window) at the cost of memory proportional to the request rate.
 *
 * Thread safety: all state access happens inside {@code synchronized}
 * methods, so a single instance can be shared safely across threads.
 */
public class SlidingWindowLogAlgorithm implements RateLimitAlgorithm {

    private final long limit;
    private final long windowSizeNanos;
    private final Deque<Long> requestTimestampsNanos = new ArrayDeque<>();

    public SlidingWindowLogAlgorithm(long limit, long windowSeconds) {
        this.limit = limit;
        this.windowSizeNanos = windowSeconds * 1_000_000_000L;
    }

    @Override
    public synchronized boolean tryConsume() {
        long now = System.nanoTime();
        evictExpired(now);
        if (requestTimestampsNanos.size() < limit) {
            requestTimestampsNanos.addLast(now);
            return true;
        }
        return false;
    }

    @Override
    public synchronized long getAvailableTokens() {
        evictExpired(System.nanoTime());
        return Math.max(0, limit - requestTimestampsNanos.size());
    }

    @Override
    public synchronized long getSecondsUntilNextToken() {
        long now = System.nanoTime();
        evictExpired(now);
        if (requestTimestampsNanos.size() < limit) {
            return 0;
        }
        long oldest = requestTimestampsNanos.peekFirst();
        long nanosUntilOldestExpires = (oldest + windowSizeNanos) - now;
        return Math.max(0, (long) Math.ceil(nanosUntilOldestExpires / 1_000_000_000.0));
    }

    private void evictExpired(long now) {
        long cutoff = now - windowSizeNanos;
        while (!requestTimestampsNanos.isEmpty() && requestTimestampsNanos.peekFirst() <= cutoff) {
            requestTimestampsNanos.pollFirst();
        }
    }
}
