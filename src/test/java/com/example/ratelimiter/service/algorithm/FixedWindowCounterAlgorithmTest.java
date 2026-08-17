package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixedWindowCounterAlgorithmTest {

    @Test
    void allowsUpToLimitWithinWindow() {
        FixedWindowCounterAlgorithm counter = new FixedWindowCounterAlgorithm(3, 60);

        assertTrue(counter.tryConsume());
        assertTrue(counter.tryConsume());
        assertTrue(counter.tryConsume());
        assertFalse(counter.tryConsume());
    }

    @Test
    void resetsInNextWindow() throws InterruptedException {
        FixedWindowCounterAlgorithm counter = new FixedWindowCounterAlgorithm(1, 1); // 1 req/sec window
        assertTrue(counter.tryConsume());
        assertFalse(counter.tryConsume());

        Thread.sleep(1100); // move into the next 1-second window

        assertTrue(counter.tryConsume());
    }
}
