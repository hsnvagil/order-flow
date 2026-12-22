package com.orderflow.api;


import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.orderflow.contracts.CreateOrderRequest;
import com.orderflow.contracts.OrderCreatedEvent;
import com.orderflow.contracts.OrderResponse;
import com.orderflow.infrastructure.entity.IdempotencyRecord;
import com.orderflow.infrastructure.entity.OrderEntity;
import com.orderflow.infrastructure.entity.OutboxMessage;
import com.orderflow.infrastructure.repository.IdempotencyRecordRepository;
import com.orderflow.infrastructure.repository.OrderRepository;
import com.orderflow.infrastructure.repository.OutboxMessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final OutboxMessageRepository outboxMessageRepository;
    private final ObjectMapper objectMapper;


    public OrderService(
            OrderRepository orderRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            OutboxMessageRepository outboxMessageRepository,
            ObjectMapper objectMapper
    ) {
        this.orderRepository = orderRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.outboxMessageRepository = outboxMessageRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Optional<IdempotencyRecord> findIdempotencyRecord(String idempotencyKey) {
        return idempotencyRecordRepository.findById(idempotencyKey);
    }

    @Transactional(readOnly = true)
    public Optional<OrderResponse> findOrderById(UUID id) {
        return orderRepository.findById(id)
                .map(o -> new OrderResponse(
                        o.getId(),
                        o.getCustomerId(),
                        o.getTotalAmount(),
                        o.getStatus(),
                        o.getCreatedAt()
                ));
    }

    @Transactional
    public IdempotencyRecord createOrderAtomically(String idempotencyKey, CreateOrderRequest request) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                request.customerId(),
                request.totalAmount(),
                "Created",
                now
        );

        OrderResponse response = new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt()
        );

        String responseJson = toJson(response);

        IdempotencyRecord idempotencyRecord = new IdempotencyRecord(
                idempotencyKey,
                HttpStatus.CREATED.value(),
                responseJson, now
        );

        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(),
                order.getId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                now
        );

        OutboxMessage outboxMessage = new OutboxMessage(
                event.eventId(),
                "OrderCreatedEvent",
                toJson(event),
                now
        );

        orderRepository.save(order);
        idempotencyRecordRepository.saveAndFlush(idempotencyRecord);
        outboxMessageRepository.save(outboxMessage);

        return idempotencyRecord;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Failed to serialize JSON payload", ex);
        }
    }
}
