package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketAlgorithmTest {

    @Test
    void allowsRequestsUpToCapacity() {
        TokenBucketAlgorithm bucket = new TokenBucketAlgorithm(3, 3, 60);

        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertFalse(bucket.tryConsume());
    }

    @Test
    void reportsRemainingTokens() {
        TokenBucketAlgorithm bucket = new TokenBucketAlgorithm(5, 5, 60);
        bucket.tryConsume();
        bucket.tryConsume();
        assertEquals(3, bucket.getAvailableTokens());
    }

    @Test
    void refillsOverTime() throws InterruptedException {
        TokenBucketAlgorithm bucket = new TokenBucketAlgorithm(2, 2, 1); // 2 tokens/second
        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertFalse(bucket.tryConsume());

        Thread.sleep(600); // wait for partial refill (~1 token)

        assertTrue(bucket.tryConsume());
    }
}
