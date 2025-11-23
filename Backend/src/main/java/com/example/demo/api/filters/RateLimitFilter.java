package com.example.demo.api.filters;

import com.example.demo.service.impl.RateLimiterService;
import com.example.demo.util.ErrorResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Order(3)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiter;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws IOException, ServletException {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        MDC.put("contextId", String.valueOf(request.getAttribute("contextId")));

        String tenantId = request.getHeader("X-Tenant-ID");

        if (tenantId == null || tenantId.isEmpty()) {
            ErrorResponseWriter.write(
                    response, 400,
                    "Bad Request",
                    "Missing X-Tenant-ID"
            );
            return;
        }

        request.setAttribute("tenantId", tenantId);

        if (!rateLimiter.allow(tenantId)) {
            ErrorResponseWriter.write(
                    response,
                    429,
                    "Rate Limit Exceeded",
                    "Try again later"
            );
            return;
        }

        chain.doFilter(request, response);
    }

}

