# Spring Boot Rate Limiter Demo

A self-contained Spring Boot project implementing **5 rate limiting
algorithms** from scratch (no external rate-limiting library), selectable
via configuration, and built to be **thread-safe under concurrent load**.

## Algorithms included

| Algorithm | Class | Behavior |
|---|---|---|
| **Token Bucket** | `TokenBucketAlgorithm` | Allows bursts up to `capacity`, then smooths out to the refill rate. Good default for most APIs. |
| **Leaky Bucket** | `LeakyBucketAlgorithm` | Strictly constant outflow rate — no burst allowance at all. |
| **Fixed Window Counter** | `FixedWindowCounterAlgorithm` | Cheapest option: one counter per fixed time window. Can allow up to 2x the limit right at window boundaries. |
| **Sliding Window Log** | `SlidingWindowLogAlgorithm` | Exact rolling limit using a timestamp log. Most accurate, memory grows with request rate. |
| **Sliding Window Counter** | `SlidingWindowCounterAlgorithm` | Weighted estimate between two fixed windows — near-accurate rolling limit at O(1) memory. Good default when Sliding Window Log is too memory-heavy. |

All five implement a common `RateLimitAlgorithm` interface
(`tryConsume()`, `getAvailableTokens()`, `getSecondsUntilNextToken()`), so
swapping algorithms is a one-line config change — no code changes needed.

## Thread safety

This was a specific design goal, not an afterthought:

- **Per-algorithm state** (bucket levels, window counters, timestamp logs) is
  only ever touched inside `synchronized` methods, so a single algorithm
  instance can be shared safely by many threads hitting the same client key
  at once — no lost updates, no over-counting.
- **Per-client storage** (`RateLimiterService`) uses a `ConcurrentHashMap`
  with `computeIfAbsent`, which guarantees only one bucket/window instance is
  ever created per client key even if many threads race to create it for the
  first time simultaneously.
- **Proof, not just a claim:** `ConcurrencyThreadSafetyTest` fires 50 threads
  × 200 attempts (10,000 concurrent calls) at each algorithm and asserts the
  number of *allowed* requests never exceeds the configured limit. Run it
  yourself with `mvn test`.

> Buckets/windows are kept **in memory** per app instance. For a
> multi-instance deployment, back this with Redis (e.g. the same math via a
> Lua script executed atomically) instead of the `ConcurrentHashMap` — that's
> the natural next step, not included here to keep the demo dependency-free.

## Requirements

- Java 17+
- Maven 3.6+
- Internet access on first build (Maven needs to download Spring Boot
  dependencies from Maven Central)

## Project structure

```
ratelimiter-demo/
├── pom.xml
├── README.md
└── src
    ├── main
    │   ├── java/com/example/ratelimiter
    │   │   ├── RateLimiterApplication.java
    │   │   ├── config/
    │   │   │   ├── RateLimiterProperties.java
    │   │   │   └── RateLimitAlgorithmType.java
    │   │   ├── controller/DemoController.java
    │   │   ├── filter/RateLimitingFilter.java
    │   │   └── service/
    │   │       ├── RateLimiterService.java
    │   │       └── algorithm/
    │   │           ├── RateLimitAlgorithm.java              (interface)
    │   │           ├── RateLimitAlgorithmFactory.java
    │   │           ├── TokenBucketAlgorithm.java
    │   │           ├── LeakyBucketAlgorithm.java
    │   │           ├── FixedWindowCounterAlgorithm.java
    │   │           ├── SlidingWindowLogAlgorithm.java
    │   │           └── SlidingWindowCounterAlgorithm.java
    │   └── resources/application.properties
    └── test/java/com/example/ratelimiter/service/algorithm
        ├── TokenBucketAlgorithmTest.java
        ├── LeakyBucketAlgorithmTest.java
        ├── FixedWindowCounterAlgorithmTest.java
        ├── SlidingWindowLogAlgorithmTest.java
        ├── SlidingWindowCounterAlgorithmTest.java
        └── ConcurrencyThreadSafetyTest.java
```

## How to run

1. **Unzip the project**:
   ```bash
   unzip ratelimiter-demo.zip
   cd ratelimiter-demo
   ```

2. **Build it**:
   ```bash
   mvn clean package
   ```

3. **Run it**:
   ```bash
   mvn spring-boot:run
   ```
   or run the built jar:
   ```bash
   java -jar target/ratelimiter-demo-1.0.0.jar
   ```

4. The app starts on **http://localhost:8080**.

> Don't have Maven installed?
> - macOS: `brew install maven`
> - Ubuntu/Debian: `sudo apt install maven`
> - Windows: download from https://maven.apache.org/download.cgi and add it to PATH
>
> Or open the folder in IntelliJ IDEA / VS Code with Java extensions and run
> `RateLimiterApplication.java` directly.

## Switching algorithms

Edit `src/main/resources/application.properties`:

```properties
ratelimiter.algorithm=TOKEN_BUCKET
# other options: LEAKY_BUCKET, FIXED_WINDOW_COUNTER, SLIDING_WINDOW_LOG, SLIDING_WINDOW_COUNTER
```

Then restart the app — no code changes required.

## Configuration reference

| Property | Default | Used by | Description |
|---|---|---|---|
| `ratelimiter.algorithm` | `TOKEN_BUCKET` | all | Which algorithm to use |
| `ratelimiter.capacity` | 10 | Token Bucket, Leaky Bucket | Max burst size |
| `ratelimiter.refill-tokens` | 10 | Token Bucket, Leaky Bucket | Tokens added back / leaked per period |
| `ratelimiter.refill-duration-seconds` | 60 | Token Bucket, Leaky Bucket | Length of the refill/leak period |
| `ratelimiter.request-limit` | 10 | Fixed Window, Sliding Log, Sliding Counter | Max requests per window |
| `ratelimiter.window-seconds` | 60 | Fixed Window, Sliding Log, Sliding Counter | Length of the window |
| `ratelimiter.client-header` | `X-API-KEY` | all | Header used to identify a client; falls back to remote IP |
| `ratelimiter.protected-path-prefix` | `/api` | all | Only paths under this prefix are rate limited |

## Trying it out

With the default config (Token Bucket, 10 requests / 60 seconds per client):

**Hit the rate-limited endpoint:**
```bash
curl -i http://localhost:8080/api/hello
```
After 10 rapid requests you'll get:
```json
{"error":"Too Many Requests","message":"Rate limit exceeded. Try again in 42 second(s).","retryAfterSeconds":42}
```
with HTTP status `429` and a `Retry-After` header.

**Check remaining tokens:**
```bash
curl http://localhost:8080/api/status
```

**Simulate different clients** (each `X-API-KEY` gets its own independent
bucket/window):
```bash
curl -H "X-API-KEY: user-1" http://localhost:8080/api/hello
curl -H "X-API-KEY: user-2" http://localhost:8080/api/hello
```

**Quick load test:**
```bash
for i in {1..15}; do curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/hello; done
```
Expect `200` for the first 10, then `429`.

## Running tests

```bash
mvn test
```

This runs unit tests for each algorithm plus `ConcurrencyThreadSafetyTest`,
which slams every algorithm with 50 concurrent threads and verifies the
allowed-request count never exceeds the configured limit — the concrete
proof that the implementations are thread-safe.

## Notes / next steps for production use

- Move bucket/window state into **Redis** for correctness across multiple
  app instances (each algorithm's math translates directly into a small,
  atomic Lua script).
- Add a scheduled cleanup task to evict buckets for clients not seen in a
  while, to bound memory usage.
- Add per-endpoint limits (extend the bucket key to include the request
  path) if different endpoints need different limits.
- Consider exposing `X-RateLimit-Limit` / `X-RateLimit-Reset` headers in
  addition to the existing `X-RateLimit-Remaining` and `Retry-After`.
