package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlidingWindowCounterAlgorithmTest {

    @Test
    void allowsUpToLimitWithinWindow() {
        SlidingWindowCounterAlgorithm counter = new SlidingWindowCounterAlgorithm(3, 60);

        assertTrue(counter.tryConsume());
        assertTrue(counter.tryConsume());
        assertTrue(counter.tryConsume());
        assertFalse(counter.tryConsume());
    }

    @Test
    void graduallyRecoversAsPreviousWindowWeightDecays() throws InterruptedException {
        SlidingWindowCounterAlgorithm counter = new SlidingWindowCounterAlgorithm(2, 1); // 2 req/sec
        assertTrue(counter.tryConsume());
        assertTrue(counter.tryConsume());
        assertFalse(counter.tryConsume());

        // The exact moment capacity frees up depends on where "now" falls within
        // the aligned window grid, so poll instead of asserting after one fixed
        // sleep - this avoids flakiness while still proving recovery happens.
        long deadlineMillis = System.currentTimeMillis() + 3000;
        boolean allowedEventually = false;
        while (System.currentTimeMillis() < deadlineMillis) {
            if (counter.tryConsume()) {
                allowedEventually = true;
                break;
            }
            Thread.sleep(50);
        }

        assertTrue(allowedEventually, "Expected a request to eventually be allowed as the previous window's weight decays");
    }
}
