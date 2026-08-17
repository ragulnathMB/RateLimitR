package com.example.ratelimiter.service.algorithm;

/**
 * Common contract implemented by every rate limiting algorithm in this
 * project. Every implementation MUST be safe to call concurrently from
 * multiple threads for the SAME instance, since one instance is shared by
 * all requests from a given client key.
 */
public interface RateLimitAlgorithm {

    /**
     * Attempts to record one request against the limit.
     *
     * @return true if the request is allowed, false if it should be rejected.
     */
    boolean tryConsume();

    /**
     * Best-effort count of requests that could still be made right now
     * (used for the X-RateLimit-Remaining header / status endpoint).
     */
    long getAvailableTokens();

    /**
     * Best-effort estimate, in seconds, of how long the caller should wait
     * before retrying (used for the Retry-After header). Returns 0 if a
     * request would currently be allowed.
     */
    long getSecondsUntilNextToken();
}
