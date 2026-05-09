package com.sun.elk_stack_demo.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * RequestLoggingFilter intercepts every HTTP request.
 *
 * It injects a unique traceId into MDC at the very start of each request.
 * This ensures ALL log lines for a single HTTP request share the same traceId,
 * making it trivial to trace a full request in Kibana with a single query:
 *   traceId: "abc-123-..."
 */
@Slf4j
@Component
@Order(1)
public class RequestLoggingFilter implements Filter {
    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        // Use incoming traceId header or generate a new one
        String traceId = request.getHeader("X-Trace-Id");
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }

        String userId = request.getHeader("X-User-Id");
        if (userId == null) userId = "anonymous";

        // Inject into MDC — these flow into EVERY log line for this request
        MDC.put("traceId", traceId);
        MDC.put("userId", userId);
        MDC.put("httpMethod", request.getMethod());
        MDC.put("requestPath", request.getRequestURI());

        // Expose traceId back to the caller in the response
        response.setHeader("X-Trace-Id", traceId);

        long start = System.currentTimeMillis();
        log.info("Incoming request - method={} path={} userId={}",
                request.getMethod(), request.getRequestURI(), userId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - start;
            log.info("Request completed - status={} durationMs={}",
                    response.getStatus(), duration);
            // Always clear MDC to prevent leaking context into the next request on this thread
            MDC.clear();
        }
    }
}


















