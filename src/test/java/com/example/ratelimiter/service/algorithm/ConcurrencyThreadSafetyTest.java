package com.example.ratelimiter.service.algorithm;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hammers each algorithm from many threads at once and asserts that the
 * number of ALLOWED requests never exceeds the configured limit. This is
 * the key proof of thread safety: without correct synchronization, a race
 * condition ("check-then-act" on shared state) would let more requests
 * through than the limit allows.
 */
class ConcurrencyThreadSafetyTest {

    private static final int THREADS = 50;
    private static final int ATTEMPTS_PER_THREAD = 200;
    private static final long LIMIT = 100; // capacity / requestLimit, depending on algorithm

    static Stream<RateLimitAlgorithm> algorithms() {
        return Stream.of(
                new TokenBucketAlgorithm(LIMIT, LIMIT, 3600),       // effectively no refill during the test
                new LeakyBucketAlgorithm(LIMIT, LIMIT, 3600),       // effectively no leak during the test
                new FixedWindowCounterAlgorithm(LIMIT, 3600),
                new SlidingWindowLogAlgorithm(LIMIT, 3600),
                new SlidingWindowCounterAlgorithm(LIMIT, 3600)
        );
    }

    @ParameterizedTest
    @MethodSource("algorithms")
    void neverAllowsMoreThanTheConfiguredLimitUnderConcurrentLoad(RateLimitAlgorithm algorithm) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(THREADS);
        AtomicInteger allowedCount = new AtomicInteger(0);

        for (int i = 0; i < THREADS; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    for (int attempt = 0; attempt < ATTEMPTS_PER_THREAD; attempt++) {
                        if (algorithm.tryConsume()) {
                            allowedCount.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // release all threads at once to maximize contention
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS), "Test threads did not finish in time");
        executor.shutdown();

        assertTrue(allowedCount.get() <= LIMIT,
                "Thread safety violated: " + allowedCount.get() + " requests allowed, limit was " + LIMIT);
    }

    /** Run the same check a few times since race conditions can be timing-dependent. */
    @RepeatedTest(3)
    void tokenBucketRepeatedConcurrencyCheck() throws InterruptedException {
        neverAllowsMoreThanTheConfiguredLimitUnderConcurrentLoad(new TokenBucketAlgorithm(LIMIT, LIMIT, 3600));
    }
}
