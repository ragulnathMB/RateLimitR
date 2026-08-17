package com.example.ratelimiter.controller;

import com.example.ratelimiter.service.RateLimiterService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class DemoController {

    private final RateLimiterService rateLimiterService;

    public DemoController(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @GetMapping("/api/hello")
    public Map<String, Object> hello() {
        return Map.of(
                "message", "Hello! Your request was allowed by the rate limiter.",
                "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/api/status")
    public Map<String, Object> status(HttpServletRequest request,
                                       @RequestHeader(value = "X-API-KEY", required = false) String apiKey) {
        String clientKey = (apiKey != null && !apiKey.isBlank()) ? apiKey : request.getRemoteAddr();
        return Map.of(
                "clientKey", clientKey,
                "availableTokens", rateLimiterService.getAvailableTokens(clientKey)
        );
    }

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
                "info", "Spring Boot Rate Limiter Demo",
                "tryMe", "GET /api/hello (rate limited), GET /api/status (check remaining tokens)"
        );
    }
}
