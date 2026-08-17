package com.example.ratelimiter.filter;

import com.example.ratelimiter.config.RateLimiterProperties;
import com.example.ratelimiter.service.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Intercepts every request under the configured protected path prefix and
 * checks it against the caller's token bucket. Requests that exceed the
 * limit receive an HTTP 429 (Too Many Requests) response.
 *
 * Client identification order:
 *   1. Value of the configured header (default: X-API-KEY), if present.
 *   2. Otherwise, the caller's remote IP address.
 */
@Component
@Order(1)
public class RateLimitingFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiterService;
    private final RateLimiterProperties properties;

    public RateLimitingFilter(RateLimiterService rateLimiterService, RateLimiterProperties properties) {
        this.rateLimiterService = rateLimiterService;
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(properties.getProtectedPathPrefix());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {

        String clientKey = resolveClientKey(request);

        if (rateLimiterService.tryConsume(clientKey)) {
            response.setHeader("X-RateLimit-Remaining",
                    String.valueOf(rateLimiterService.getAvailableTokens(clientKey)));
            filterChain.doFilter(request, response);
        } else {
            long retryAfterSeconds = rateLimiterService.getSecondsUntilNextToken(clientKey);
            response.setStatus(429); // HttpStatus.TOO_MANY_REQUESTS
            response.setContentType("application/json");
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.getWriter().write(String.format(
                    "{\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Try again in %d second(s).\",\"retryAfterSeconds\":%d}",
                    retryAfterSeconds, retryAfterSeconds));
        }
    }

    private String resolveClientKey(HttpServletRequest request) {
        String header = request.getHeader(properties.getClientHeader());
        if (header != null && !header.isBlank()) {
            return header;
        }
        return request.getRemoteAddr();
    }
}
