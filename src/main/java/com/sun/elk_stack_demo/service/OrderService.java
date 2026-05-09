package com.sun.elk_stack_demo.service;

import com.sun.elk_stack_demo.model.Order;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OrderService demonstrates structured logging patterns with MDC (Mapped Diagnostic Context).
 *
 * MDC allows you to attach contextual key-value data to log entries automatically.
 * In the ELK stack, these MDC fields appear as searchable fields in Elasticsearch/Kibana.
 *
 * Example Kibana query: traceId:"abc-123" to find all logs for one request.
 */
@Slf4j
@Service
public class OrderService {

    // In-memory store (replace with a real DB in production)
    private final Map<String, Order> orderStore = new ConcurrentHashMap<>();

    public Order createOrder(Order order) {
        String orderId = UUID.randomUUID().toString();
        order.setId(orderId);
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());

        // MDC: attach orderId to ALL subsequent log statements in this call
        MDC.put("orderId", orderId);
        MDC.put("productName", order.getProductName());

        log.info("Creating new order - product={} qty={} price={}",
                order.getProductName(), order.getQuantity(), order.getPrice());

        orderStore.put(orderId, order);

        log.info("Order created and persisted to store - status={}", order.getStatus());

        // Simulate some business logic
        if (order.getPrice() > 1000) {
            log.warn("High-value order detected - triggering manual review - total={}",
                    order.getPrice() * order.getQuantity());
        }

        MDC.remove("orderId");
        MDC.remove("productName");

        return order;
    }

    public Order getOrder(String orderId) {
        MDC.put("orderId", orderId);

        log.debug("Fetching order from store");
        Order order = orderStore.get(orderId);

        if (order == null) {
            log.warn("Order not found - orderId={}", orderId);
            MDC.remove("orderId");
            return null;
        }

        log.info("Order retrieved - status={} product={}", order.getStatus(), order.getProductName());
        MDC.remove("orderId");
        return order;
    }

    public List<Order> getAllOrders() {
        log.info("Fetching all orders - count={}", orderStore.size());
        return new ArrayList<>(orderStore.values());
    }

    public Order updateOrderStatus(String orderId, String newStatus) {
        MDC.put("orderId", orderId);
        MDC.put("newStatus", newStatus);

        Order order = orderStore.get(orderId);
        if (order == null) {
            log.error("Cannot update status - order not found - orderId={}", orderId);
            MDC.clear();
            return null;
        }

        String oldStatus = order.getStatus();
        order.setStatus(newStatus);
        orderStore.put(orderId, order);

        log.info("Order status updated - from={} to={}", oldStatus, newStatus);

        if ("CANCELLED".equals(newStatus)) {
            log.warn("Order was cancelled - orderId={} product={}",
                    orderId, order.getProductName());
        }

        MDC.remove("orderId");
        MDC.remove("newStatus");
        return order;
    }

    /**
     * Simulates an error scenario - useful for testing error log visibility in Kibana
     */
    public void simulateError(String scenario) {
        MDC.put("errorScenario", scenario);
        log.error("Simulated error triggered - scenario={} - this is intentional for ELK demo", scenario);

        try {
            if ("npe".equals(scenario)) {
                throw new NullPointerException("Simulated NPE for ELK demo");
            } else if ("illegal".equals(scenario)) {
                throw new IllegalArgumentException("Simulated illegal argument for ELK demo");
            }
        } catch (Exception e) {
            // Log with stack trace - Logstash will capture and index the full trace
            log.error("Exception caught during simulated error", e);
        } finally {
            MDC.remove("errorScenario");
        }
    }
}
