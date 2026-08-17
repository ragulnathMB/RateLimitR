package com.example.ratelimiter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration for the rate limiter.
 * Bind from application.properties keys prefixed with "ratelimiter".
 */
@ConfigurationProperties(prefix = "ratelimiter")
public class RateLimiterProperties {

    /** Which algorithm to use. See {@link RateLimitAlgorithmType}. */
    private RateLimitAlgorithmType algorithm = RateLimitAlgorithmType.TOKEN_BUCKET;

    /** Maximum number of tokens the bucket can hold (burst capacity). Used by TOKEN_BUCKET and LEAKY_BUCKET. */
    private long capacity = 10;

    /** Number of tokens added back / leaked every refill period. Used by TOKEN_BUCKET and LEAKY_BUCKET. */
    private long refillTokens = 10;

    /** Duration (in seconds) of the refill/leak period. Used by TOKEN_BUCKET and LEAKY_BUCKET. */
    private long refillDurationSeconds = 60;

    /** Max requests allowed per window. Used by FIXED_WINDOW_COUNTER, SLIDING_WINDOW_LOG, SLIDING_WINDOW_COUNTER. */
    private long requestLimit = 10;

    /** Window length in seconds. Used by FIXED_WINDOW_COUNTER, SLIDING_WINDOW_LOG, SLIDING_WINDOW_COUNTER. */
    private long windowSeconds = 60;

    /** HTTP header used to identify a client. Falls back to remote IP if absent. */
    private String clientHeader = "X-API-KEY";

    /** URL prefix that the rate limiting filter should apply to. */
    private String protectedPathPrefix = "/api";

    public RateLimitAlgorithmType getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(RateLimitAlgorithmType algorithm) {
        this.algorithm = algorithm;
    }

    public long getRequestLimit() {
        return requestLimit;
    }

    public void setRequestLimit(long requestLimit) {
        this.requestLimit = requestLimit;
    }

    public long getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public long getCapacity() {
        return capacity;
    }

    public void setCapacity(long capacity) {
        this.capacity = capacity;
    }

    public long getRefillTokens() {
        return refillTokens;
    }

    public void setRefillTokens(long refillTokens) {
        this.refillTokens = refillTokens;
    }

    public long getRefillDurationSeconds() {
        return refillDurationSeconds;
    }

    public void setRefillDurationSeconds(long refillDurationSeconds) {
        this.refillDurationSeconds = refillDurationSeconds;
    }

    public String getClientHeader() {
        return clientHeader;
    }

    public void setClientHeader(String clientHeader) {
        this.clientHeader = clientHeader;
    }

    public String getProtectedPathPrefix() {
        return protectedPathPrefix;
    }

    public void setProtectedPathPrefix(String protectedPathPrefix) {
        this.protectedPathPrefix = protectedPathPrefix;
    }
}
