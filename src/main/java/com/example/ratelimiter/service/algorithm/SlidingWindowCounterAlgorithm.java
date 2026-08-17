package com.example.ratelimiter.service.algorithm;

/**
 * Sliding Window Counter algorithm.
 *
 * A hybrid of Fixed Window and Sliding Window Log: it keeps two fixed-window
 * counters (previous and current) and estimates the request count in the
 * trailing window as a weighted sum:
 *
 *   estimatedCount = currentWindowCount
 *                   + previousWindowCount * (overlapFractionWithPreviousWindow)
 *
 * This approximates a true sliding window far more cheaply than logging
 * every timestamp (O(1) memory), and avoids the 2x boundary-burst problem
 * that plain Fixed Window has.
 *
 * Thread safety: all state access happens inside {@code synchronized}
 * methods, so a single instance can be shared safely across threads.
 */
public class SlidingWindowCounterAlgorithm implements RateLimitAlgorithm {

    private final long limit;
    private final long windowSizeNanos;

    private long currentWindowStartNanos;
    private long currentWindowCount;
    private long previousWindowCount;

    public SlidingWindowCounterAlgorithm(long limit, long windowSeconds) {
        this.limit = limit;
        this.windowSizeNanos = windowSeconds * 1_000_000_000L;
        this.currentWindowStartNanos = alignedWindowStart(System.nanoTime());
        this.currentWindowCount = 0;
        this.previousWindowCount = 0;
    }

    @Override
    public synchronized boolean tryConsume() {
        rotateWindowIfNeeded();
        if (estimatedCount() < limit) {
            currentWindowCount++;
            return true;
        }
        return false;
    }

    @Override
    public synchronized long getAvailableTokens() {
        rotateWindowIfNeeded();
        return Math.max(0, limit - estimatedCount());
    }

    @Override
    public synchronized long getSecondsUntilNextToken() {
        rotateWindowIfNeeded();
        if (estimatedCount() < limit) {
            return 0;
        }
        long windowEndNanos = currentWindowStartNanos + windowSizeNanos;
        long remainingNanos = windowEndNanos - System.nanoTime();
        return Math.max(0, (long) Math.ceil(remainingNanos / 1_000_000_000.0));
    }

    /** Weighted estimate of requests within the trailing window, rounded down. */
    private long estimatedCount() {
        double elapsedInCurrentWindow = System.nanoTime() - currentWindowStartNanos;
        double overlapFraction = 1.0 - Math.min(1.0, elapsedInCurrentWindow / windowSizeNanos);
        double estimate = currentWindowCount + (previousWindowCount * overlapFraction);
        return (long) estimate;
    }

    private void rotateWindowIfNeeded() {
        long now = System.nanoTime();
        if (now - currentWindowStartNanos >= windowSizeNanos) {
            long windowsElapsed = (now - currentWindowStartNanos) / windowSizeNanos;
            if (windowsElapsed == 1) {
                // Exactly one window rolled over: current becomes previous.
                previousWindowCount = currentWindowCount;
            } else {
                // More than one window has passed with no traffic; nothing carries over.
                previousWindowCount = 0;
            }
            currentWindowCount = 0;
            currentWindowStartNanos = alignedWindowStart(now);
        }
    }

    private long alignedWindowStart(long nowNanos) {
        return nowNanos - (nowNanos % windowSizeNanos);
    }
}
