package com.example.ratelimiter.config;

/**
 * The set of rate limiting algorithms selectable via
 * {@code ratelimiter.algorithm} in application.properties.
 */
public enum RateLimitAlgorithmType {
    TOKEN_BUCKET,
    LEAKY_BUCKET,
    FIXED_WINDOW_COUNTER,
    SLIDING_WINDOW_LOG,
    SLIDING_WINDOW_COUNTER
}
