package com.example.ratelimiter.service.algorithm;

/**
 * Leaky Bucket algorithm (as a meter, not as a queue).
 *
 * Think of the bucket as filling up with "water" (one unit per request) and
 * leaking at a constant rate. A request is allowed only if there's room left
 * in the bucket after accounting for how much has leaked out since the last
 * check. Unlike Token Bucket, this smooths bursts into a strictly constant
 * outflow rate rather than allowing a burst up to capacity every window.
 *
 * Thread safety: all state access happens inside {@code synchronized}
 * methods, so a single instance can be shared safely across threads.
 */
public class LeakyBucketAlgorithm implements RateLimitAlgorithm {

    private final long capacity;
    private final double leakPerNano;

    private double currentLevel;
    private long lastLeakTimestampNanos;

    public LeakyBucketAlgorithm(long capacity, long leakAmount, long leakDurationSeconds) {
        this.capacity = capacity;
        this.currentLevel = 0;
        this.leakPerNano = leakAmount / (leakDurationSeconds * 1_000_000_000.0);
        this.lastLeakTimestampNanos = System.nanoTime();
    }

    @Override
    public synchronized boolean tryConsume() {
        leak();
        if (currentLevel + 1.0 <= capacity) {
            currentLevel += 1.0;
            return true;
        }
        return false;
    }

    @Override
    public synchronized long getAvailableTokens() {
        leak();
        return (long) (capacity - currentLevel);
    }

    @Override
    public synchronized long getSecondsUntilNextToken() {
        leak();
        if (currentLevel + 1.0 <= capacity) {
            return 0;
        }
        double excess = (currentLevel + 1.0) - capacity;
        double nanosNeeded = excess / leakPerNano;
        return (long) Math.ceil(nanosNeeded / 1_000_000_000.0);
    }

    private void leak() {
        long now = System.nanoTime();
        long elapsedNanos = now - lastLeakTimestampNanos;
        if (elapsedNanos <= 0) {
            return;
        }
        double leaked = elapsedNanos * leakPerNano;
        if (leaked > 0) {
            currentLevel = Math.max(0, currentLevel - leaked);
            lastLeakTimestampNanos = now;
        }
    }
}
