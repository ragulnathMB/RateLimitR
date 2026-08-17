package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlidingWindowLogAlgorithmTest {

    @Test
    void allowsUpToLimitWithinWindow() {
        SlidingWindowLogAlgorithm log = new SlidingWindowLogAlgorithm(3, 60);

        assertTrue(log.tryConsume());
        assertTrue(log.tryConsume());
        assertTrue(log.tryConsume());
        assertFalse(log.tryConsume());
    }

    @Test
    void oldRequestsExpireOutOfTheWindow() throws InterruptedException {
        SlidingWindowLogAlgorithm log = new SlidingWindowLogAlgorithm(1, 1); // 1 req/sec window
        assertTrue(log.tryConsume());
        assertFalse(log.tryConsume());

        Thread.sleep(1100); // the first request should now be outside the 1-second window

        assertTrue(log.tryConsume());
    }
}
