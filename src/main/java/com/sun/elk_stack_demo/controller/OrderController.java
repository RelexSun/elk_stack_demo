package com.sun.elk_stack_demo.controller;

import com.sun.elk_stack_demo.model.Order;
import com.sun.elk_stack_demo.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller demonstrating HTTP-level logging with MDC context.
 * Every incoming request gets a unique traceId injected into MDC so
 * all logs across the request lifecycle share the same traceId field in Kibana.
 */
@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    // ---------- CREATE ----------

    @PostMapping
    public ResponseEntity<Order> createOrder(@Valid @RequestBody Order order,
                                             @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId) {
        String traceId = UUID.randomUUID().toString();
        MDC.put("traceId", traceId);
        MDC.put("userId", userId);
        MDC.put("requestPath", "/api/orders");

        log.info("POST /api/orders - userId={} traceId={}", userId, traceId);

        Order created = orderService.createOrder(order);

        log.info("Order creation successful - orderId={}", created.getId());
        MDC.clear();

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ---------- READ ----------

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable String id) {
        MDC.put("traceId", UUID.randomUUID().toString());
        MDC.put("requestPath", "/api/orders/" + id);

        log.info("GET /api/orders/{}", id);
        Order order = orderService.getOrder(id);

        MDC.clear();
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }

    @GetMapping
    public ResponseEntity<List<Order>> getAllOrders() {
        MDC.put("traceId", UUID.randomUUID().toString());
        MDC.put("requestPath", "/api/orders");

        log.info("GET /api/orders - fetching all");
        List<Order> orders = orderService.getAllOrders();

        log.info("Returning {} orders", orders.size());
        MDC.clear();
        return ResponseEntity.ok(orders);
    }

    // ---------- UPDATE ----------

    @PatchMapping("/{id}/status")
    public ResponseEntity<Order> updateStatus(@PathVariable String id,
                                              @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        MDC.put("traceId", UUID.randomUUID().toString());
        MDC.put("requestPath", "/api/orders/" + id + "/status");

        log.info("PATCH /api/orders/{}/status - newStatus={}", id, newStatus);

        Order updated = orderService.updateOrderStatus(id, newStatus);
        MDC.clear();

        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }

    // ---------- SIMULATE LOG SCENARIOS ----------

    /**
     * Trigger various log levels to see them in Kibana.
     * GET /api/orders/simulate/error?scenario=npe
     * GET /api/orders/simulate/error?scenario=illegal
     */
    @GetMapping("/simulate/error")
    public ResponseEntity<Map<String, String>> simulateError(
            @RequestParam(defaultValue = "npe") String scenario) {

        MDC.put("traceId", UUID.randomUUID().toString());
        log.warn("Simulating error scenario={}", scenario);
        orderService.simulateError(scenario);
        MDC.clear();

        return ResponseEntity.ok(Map.of(
                "message", "Error simulation complete - check Kibana",
                "scenario", scenario
        ));
    }

    /**
     * Generates a burst of log entries at different levels.
     * Useful for populating Kibana with varied data quickly.
     */
    @GetMapping("/simulate/logs")
    public ResponseEntity<Map<String, String>> simulateLogs() {
        String traceId = UUID.randomUUID().toString();
        MDC.put("traceId", traceId);

        log.debug("DEBUG - system health check initiated");
        log.info("INFO  - processing batch job");
        log.warn("WARN  - batch queue growing - size=42");
        log.error("ERROR - failed to connect to payment gateway (simulated)");
        log.info("INFO  - retrying payment gateway connection");
        log.info("INFO  - payment gateway connection restored");

        MDC.clear();
        return ResponseEntity.ok(Map.of(
                "message", "Logs generated - check Kibana",
                "traceId", traceId
        ));
    }
}
