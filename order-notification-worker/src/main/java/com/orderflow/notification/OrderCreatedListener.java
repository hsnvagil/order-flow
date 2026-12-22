package com.orderflow.notification;


import tools.jackson.databind.ObjectMapper;
import com.orderflow.contracts.OrderCreatedEvent;
import com.orderflow.contracts.OrderMessagingConstants;
import com.orderflow.infrastructure.entity.InboxMessage;
import com.orderflow.infrastructure.repository.InboxMessageRepository;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;


@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);
    private static final int MAX_RETRIES = 3;

    private final InboxMessageRepository inboxMessageRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public OrderCreatedListener(InboxMessageRepository inboxMessageRepository, RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.inboxMessageRepository = inboxMessageRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    @Value("false")
    private boolean simulateFailure;


    @RabbitListener(queues = OrderMessagingConstants.ORDER_CREATED_QUEUE, ackMode = "MANUAL")
    public void handleMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String payloadJson = new String(message.getBody(), StandardCharsets.UTF_8);

        OrderCreatedEvent event;
        try {
            event = objectMapper.readValue(payloadJson, OrderCreatedEvent.class);
        } catch (Exception ex) {
            log.error("Invalid message payload. Moving directly to DLQ.", ex);
            publishToDlq(message, ex.getMessage());
            channel.basicAck(deliveryTag, false);
            return;
        }

        UUID messageId = parseMessageId(message.getMessageProperties().getMessageId(), event.eventId());
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                processOrderEvent(messageId, event);
                channel.basicAck(deliveryTag, false);
                return;
            } catch (Exception ex) {
                lastException = ex;
                log.warn(
                        "Attempt {}/{} failed for message {} (OrderId={}).",
                        attempt,
                        MAX_RETRIES,
                        messageId,
                        event.orderId(),
                        ex
                );

                if (attempt < MAX_RETRIES) {
                    sleepQuietly((long) Math.pow(2, attempt - 1) * 1000L);
                }
            }
        }

        log.error(
                "Message {} (OrderId={}) failed after {} attempts. Routing to DLQ.",
                messageId,
                event.orderId(),
                MAX_RETRIES,
                lastException
        );

        String reason = lastException == null ? "Unknown error" : lastException.getMessage();
        publishToDlq(message, reason == null ? "Unknown error" : reason);
        channel.basicAck(deliveryTag, false);
    }

    private void processOrderEvent(UUID messageId, OrderCreatedEvent event) {
        if (inboxMessageRepository.existsById(messageId)) {
            log.info("Duplicate message {} already in inbox. Skipping.", messageId);
            return;
        }

        if (simulateFailure) {
            throw new IllegalStateException("Simulated notification processing failure.");
        }

        log.info(
                "Notification processed for Order {}, Customer {}, Amount {}.",
                event.orderId(),
                event.customerId(),
                event.totalAmount()
        );

        try {
            inboxMessageRepository.save(new InboxMessage(messageId, OffsetDateTime.now(ZoneOffset.UTC)));
        } catch (DataIntegrityViolationException ex) {
            log.info("Concurrent duplicate message {} detected via inbox PK. Skipping.", messageId);
        }
    }

    private void publishToDlq(Message originalMessage, String errorReason) {
        MessageProperties props = new MessageProperties();
        props.setMessageId(originalMessage.getMessageProperties().getMessageId());
        props.setType(originalMessage.getMessageProperties().getType());
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        props.setHeader("x-original-queue", OrderMessagingConstants.ORDER_CREATED_QUEUE);
        props.setHeader("x-error", errorReason.length() > 500 ? errorReason.substring(0, 500) : errorReason);
        props.setHeader("x-failed-at", OffsetDateTime.now(ZoneOffset.UTC).toString());

        Message dlqMessage = new Message(originalMessage.getBody(), props);
        rabbitTemplate.send("", OrderMessagingConstants.ORDER_CREATED_DLQ, dlqMessage);
    }

    private UUID parseMessageId(String rawMessageId, UUID fallback) {
        if (rawMessageId == null || rawMessageId.isBlank()) {
            return fallback;
        }
        try {
            return UUID.fromString(rawMessageId);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
