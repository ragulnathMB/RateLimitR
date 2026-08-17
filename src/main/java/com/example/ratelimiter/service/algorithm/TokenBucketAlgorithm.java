package com.example.ratelimiter.service.algorithm;

/**
 * Token Bucket algorithm.
 *
 * The bucket starts full. Every call first "tops up" tokens based on how
 * much time has elapsed since the last refill, then attempts to remove one
 * token. Allows short bursts up to {@code capacity}, then smooths out to the
 * configured refill rate.
 *
 * Thread safety: all state access happens inside {@code synchronized}
 * methods, so a single instance can be shared safely across threads.
 */
public class TokenBucketAlgorithm implements RateLimitAlgorithm {

    private final long capacity;
    private final double refillTokensPerNano;

    private double availableTokens;
    private long lastRefillTimestampNanos;

    public TokenBucketAlgorithm(long capacity, long refillTokens, long refillDurationSeconds) {
        this.capacity = capacity;
        this.availableTokens = capacity;
        this.refillTokensPerNano = refillTokens / (refillDurationSeconds * 1_000_000_000.0);
        this.lastRefillTimestampNanos = System.nanoTime();
    }

    @Override
    public synchronized boolean tryConsume() {
        refill();
        if (availableTokens >= 1.0) {
            availableTokens -= 1.0;
            return true;
        }
        return false;
    }

    @Override
    public synchronized long getAvailableTokens() {
        refill();
        return (long) availableTokens;
    }

    @Override
    public synchronized long getSecondsUntilNextToken() {
        refill();
        if (availableTokens >= 1.0) {
            return 0;
        }
        double tokensNeeded = 1.0 - availableTokens;
        double nanosNeeded = tokensNeeded / refillTokensPerNano;
        return (long) Math.ceil(nanosNeeded / 1_000_000_000.0);
    }

    private void refill() {
        long now = System.nanoTime();
        long elapsedNanos = now - lastRefillTimestampNanos;
        if (elapsedNanos <= 0) {
            return;
        }
        double tokensToAdd = elapsedNanos * refillTokensPerNano;
        if (tokensToAdd > 0) {
            availableTokens = Math.min(capacity, availableTokens + tokensToAdd);
            lastRefillTimestampNanos = now;
        }
    }
}
