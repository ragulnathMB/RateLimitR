package com.example.ratelimiter.service.algorithm;

import com.example.ratelimiter.config.RateLimitAlgorithmType;
import com.example.ratelimiter.config.RateLimiterProperties;
import org.springframework.stereotype.Component;

/**
 * Builds a new {@link RateLimitAlgorithm} instance according to the
 * currently configured {@code ratelimiter.algorithm} property. A brand new
 * instance is created per client key (each client gets its own independent
 * bucket/window/log).
 */
@Component
public class RateLimitAlgorithmFactory {

    private final RateLimiterProperties properties;

    public RateLimitAlgorithmFactory(RateLimiterProperties properties) {
        this.properties = properties;
    }

    public RateLimitAlgorithm create() {
        RateLimitAlgorithmType type = properties.getAlgorithm();
        return switch (type) {
            case TOKEN_BUCKET -> new TokenBucketAlgorithm(
                    properties.getCapacity(),
                    properties.getRefillTokens(),
                    properties.getRefillDurationSeconds());

            case LEAKY_BUCKET -> new LeakyBucketAlgorithm(
                    properties.getCapacity(),
                    properties.getRefillTokens(),
                    properties.getRefillDurationSeconds());

            case FIXED_WINDOW_COUNTER -> new FixedWindowCounterAlgorithm(
                    properties.getRequestLimit(),
                    properties.getWindowSeconds());

            case SLIDING_WINDOW_LOG -> new SlidingWindowLogAlgorithm(
                    properties.getRequestLimit(),
                    properties.getWindowSeconds());

            case SLIDING_WINDOW_COUNTER -> new SlidingWindowCounterAlgorithm(
                    properties.getRequestLimit(),
                    properties.getWindowSeconds());
        };
    }
}
