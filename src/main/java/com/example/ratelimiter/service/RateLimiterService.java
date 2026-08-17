package com.example.ratelimiter.service;

import com.example.ratelimiter.service.algorithm.RateLimitAlgorithm;
import com.example.ratelimiter.service.algorithm.RateLimitAlgorithmFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Keeps one {@link RateLimitAlgorithm} instance per client key (e.g. API key
 * or IP address) and exposes a simple allow/deny check. The concrete
 * algorithm (token bucket, leaky bucket, fixed window, etc.) is chosen via
 * {@code ratelimiter.algorithm} and built by {@link RateLimitAlgorithmFactory}.
 *
 * Thread safety:
 *  - The bucket-per-client map is a {@link ConcurrentHashMap}; concurrent
 *    calls for different keys never block each other, and
 *    {@code computeIfAbsent} guarantees only one instance is ever created
 *    per key even under concurrent first-access.
 *  - Each individual {@link RateLimitAlgorithm} implementation is internally
 *    synchronized, so concurrent calls for the SAME key are also safe.
 *
 * Buckets are kept in memory, so this implementation is per-instance. For a
 * multi-instance deployment you would back this with Redis (e.g. using the
 * same algorithm math via Lua scripts) instead of a ConcurrentHashMap.
 */
@Service
public class RateLimiterService {

    private final RateLimitAlgorithmFactory algorithmFactory;
    private final ConcurrentMap<String, RateLimitAlgorithm> buckets = new ConcurrentHashMap<>();

    public RateLimiterService(RateLimitAlgorithmFactory algorithmFactory) {
        this.algorithmFactory = algorithmFactory;
    }

    public boolean tryConsume(String clientKey) {
        return resolveBucket(clientKey).tryConsume();
    }

    public long getAvailableTokens(String clientKey) {
        return resolveBucket(clientKey).getAvailableTokens();
    }

    public long getSecondsUntilNextToken(String clientKey) {
        return resolveBucket(clientKey).getSecondsUntilNextToken();
    }

    private RateLimitAlgorithm resolveBucket(String clientKey) {
        return buckets.computeIfAbsent(clientKey, key -> algorithmFactory.create());
    }
}
