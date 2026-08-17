package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeakyBucketAlgorithmTest {

    @Test
    void allowsRequestsUpToCapacityThenRejects() {
        LeakyBucketAlgorithm bucket = new LeakyBucketAlgorithm(3, 3, 60);

        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertFalse(bucket.tryConsume());
    }

    @Test
    void freesUpSpaceAsItLeaks() throws InterruptedException {
        LeakyBucketAlgorithm bucket = new LeakyBucketAlgorithm(2, 2, 1); // leaks 2/sec
        assertTrue(bucket.tryConsume());
        assertTrue(bucket.tryConsume());
        assertFalse(bucket.tryConsume());

        Thread.sleep(600); // ~1 unit should have leaked out

        assertTrue(bucket.tryConsume());
    }
}
