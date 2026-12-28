package com.edgareldy.springsecuritytutorial.filter;

import org.springframework.web.util.UrlPathHelper;
import com.edgareldy.springsecuritytutorial.config.RateLimitProperties;
import com.edgareldy.springsecuritytutorial.dto.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limits how often one address may call each public authentication endpoint,
 * to slow down password and code guessing and email flooding. Buckets live in
 * memory: several instances would need a shared store. Not a component, so that
 * it only runs inside the security filter chain.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final Cache<String, Bucket> buckets;

    public RateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.period())
                .maximumSize(100_000)
                .build();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = path(request);
        boolean limited = path.startsWith("/api/v1/password-reset/")
                || path.startsWith("/api/v1/auth/")
                && !path.endsWith("/refresh-token") && !path.endsWith("/logout");
        return !properties.enabled() || !"POST".equals(request.getMethod()) || !limited;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        Bucket bucket = buckets.get(request.getRemoteAddr() + ' ' + path(request), key -> Bucket.builder()
                .addLimit(limit -> limit.capacity(properties.capacity())
                        .refillGreedy(properties.capacity(), properties.period()))
                .build());
        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(properties.period().toSeconds()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error("Too many requests, try again later")));
    }

    private String path(HttpServletRequest request) {
        // Decoded, like the path Spring Security and MVC route on: "%61uth" is "auth".
        return new UrlPathHelper().getPathWithinApplication(request);
    }
}
