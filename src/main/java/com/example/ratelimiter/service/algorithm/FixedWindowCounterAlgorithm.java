package com.example.ratelimiter.service.algorithm;

/**
 * Fixed Window Counter algorithm.
 *
 * Time is divided into fixed-size windows (e.g. every 60 seconds). Each
 * window has its own counter; a request is allowed if the counter for the
 * CURRENT window is below the limit. Simple and cheap, but can allow up to
 * 2x the limit at window boundaries (a burst at the end of one window plus a
 * burst at the start of the next).
 *
 * Thread safety: all state access happens inside {@code synchronized}
 * methods, so a single instance can be shared safely across threads.
 */
public class FixedWindowCounterAlgorithm implements RateLimitAlgorithm {

    private final long limit;
    private final long windowSizeNanos;

    private long currentWindowStartNanos;
    private long countInWindow;

    public FixedWindowCounterAlgorithm(long limit, long windowSeconds) {
        this.limit = limit;
        this.windowSizeNanos = windowSeconds * 1_000_000_000L;
        this.currentWindowStartNanos = alignedWindowStart(System.nanoTime());
        this.countInWindow = 0;
    }

    @Override
    public synchronized boolean tryConsume() {
        rotateWindowIfNeeded();
        if (countInWindow < limit) {
            countInWindow++;
            return true;
        }
        return false;
    }

    @Override
    public synchronized long getAvailableTokens() {
        rotateWindowIfNeeded();
        return Math.max(0, limit - countInWindow);
    }

    @Override
    public synchronized long getSecondsUntilNextToken() {
        rotateWindowIfNeeded();
        if (countInWindow < limit) {
            return 0;
        }
        long windowEndNanos = currentWindowStartNanos + windowSizeNanos;
        long remainingNanos = windowEndNanos - System.nanoTime();
        return Math.max(0, (long) Math.ceil(remainingNanos / 1_000_000_000.0));
    }

    private void rotateWindowIfNeeded() {
        long now = System.nanoTime();
        if (now - currentWindowStartNanos >= windowSizeNanos) {
            currentWindowStartNanos = alignedWindowStart(now);
            countInWindow = 0;
        }
    }

    private long alignedWindowStart(long nowNanos) {
        // Align window boundaries to a fixed reference point so consecutive
        // windows are contiguous rather than restarting relative to first use.
        return nowNanos - (nowNanos % windowSizeNanos);
    }
}
