package com.hussi.rag.filter;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.Cache;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implements API Key authentication and a simple in-memory rate limiting mechanism.
 * Authentication: Requires RAG_API_KEY environment variable.
 * Rate Limiting: Limits to 5 requests per second per IP address (simple implementation).
 */
@Component
@Slf4j
public class ApiKeyInterceptor implements HandlerInterceptor {


    @Value("${rag.api.key}")
    private String requiredApiKey;

    private static final String API_KEY_HEADER = "X-API-KEY";

    // Simple in-memory rate limiting based on IP address
    private final Cache<String, AtomicInteger> requestCounts;
    private static final int MAX_REQUESTS_PER_SECOND = 5;

    public ApiKeyInterceptor() {
        // Configure cache to expire after 1 second
        this.requestCounts = CacheBuilder.newBuilder()
                .expireAfterWrite(1, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        if (uri.contains("/actuator/health") || uri.contains("/swagger-ui.html") || uri.contains("/v3/api-docs")) {
            return true;
        }

        // 1. Authentication Check
        String apiKey = request.getHeader(API_KEY_HEADER);

        if (requiredApiKey == null || requiredApiKey.isEmpty()) {
            log.error("API Key not configured on server (RAG_API_KEY missing).");
            response.sendError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "API Key not configured on server.");
            return false;
        }

        if (apiKey == null || !apiKey.equals(requiredApiKey)) {
            log.warn("Unauthorized access attempt. Invalid or missing API key.");
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Invalid or missing " + API_KEY_HEADER + " header.");
            return false;
        }

        // 2. Rate Limiting Check
        String clientIp = request.getRemoteAddr();
        AtomicInteger count = requestCounts.get(clientIp, () -> new AtomicInteger(0));
        if (count.incrementAndGet() > MAX_REQUESTS_PER_SECOND) {
            log.warn("Rate limit exceeded for IP: {}", clientIp);
            response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(),
                    "Rate limit exceeded: Max " + MAX_REQUESTS_PER_SECOND + " requests per second.");
            return false;
        }
        return true;
    }
}
