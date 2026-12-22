package com.orderflow.api;

import com.orderflow.contracts.CreateOrderRequest;
import com.orderflow.infrastructure.entity.IdempotencyRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "ok"));
    }

    @GetMapping("/api/orders/{id}")
    public ResponseEntity<?> getOrderById(@PathVariable UUID id) {
        return orderService.findOrderById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/api/orders")
    public ResponseEntity<?> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String rawIdempotencyKey,
            @RequestBody CreateOrderRequest request
    ) {
        if (rawIdempotencyKey == null || rawIdempotencyKey.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Idempotency-Key header is required."));
        }

        String idempotencyKey = rawIdempotencyKey.trim();

        if (request == null || request.customerId() == null || request.totalAmount() == null
                || request.totalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "customerId is required and totalAmount must be greater than 0."));
        }

        var existing = orderService.findIdempotencyRecord(idempotencyKey);
        if (existing.isPresent()) {
            return toJsonResponse(existing.get());
        }

        try {
            IdempotencyRecord created = orderService.createOrderAtomically(idempotencyKey, request);
            return toJsonResponse(created);
        } catch (DataIntegrityViolationException ex) {
            return orderService.findIdempotencyRecord(idempotencyKey)
                    .<ResponseEntity<?>>map(this::toJsonResponse)
                    .orElseThrow(() -> ex);
        }
    }

    private ResponseEntity<String> toJsonResponse(IdempotencyRecord record) {
        return ResponseEntity
                .status(record.getStatusCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(record.getResponseBody());
    }
}
