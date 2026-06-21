package com.telecom.campaign.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Intercepts every request and checks for a valid X-API-KEY header.
 * Returns HTTP 401 immediately when the key is missing or wrong.
 *
 * The key is configured in application.properties → api.key
 * CRM systems pass it as:  X-API-KEY: telecom-secret-key-2026
 */
@Component
@Slf4j
public class ApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER_NAME = "X-API-KEY";

    @Value("${api.key}")
    private String validApiKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String providedKey = request.getHeader(HEADER_NAME);
        if (providedKey == null || !providedKey.equals(validApiKey)) {
            log.warn("Blocked request from {} — missing or invalid {}", request.getRemoteAddr(), HEADER_NAME);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"error\":\"Unauthorized — include a valid X-API-KEY header\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
