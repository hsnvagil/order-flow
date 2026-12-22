package com.orderflow.outbox;

import com.orderflow.contracts.OrderMessagingConstants;
import com.orderflow.infrastructure.entity.OutboxMessage;
import com.orderflow.infrastructure.repository.OutboxMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxMessageRepository outboxMessageRepository;
    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(OutboxMessageRepository outboxMessageRepository, RabbitTemplate rabbitTemplate) {
        this.outboxMessageRepository = outboxMessageRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Scheduled(fixedDelay = 2000)
    public void publishPendingMessages() {
        List<OutboxMessage> pending = outboxMessageRepository.findTop20ByProcessedAtIsNullOrderByOccurredAtAsc();
        if (pending.isEmpty()) {
            return;
        }

        for (OutboxMessage outbox : pending) {
            try {
                MessageProperties props = new MessageProperties();
                props.setMessageId(outbox.getId().toString());
                props.setType(outbox.getEventType());
                props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);

                Message message = new Message(outbox.getPayloadJson().getBytes(StandardCharsets.UTF_8), props);

                rabbitTemplate.send(
                        OrderMessagingConstants.EXCHANGE_NAME,
                        OrderMessagingConstants.ORDER_CREATED_ROUTING_KEY,
                        message
                );

                outbox.setProcessedAt(OffsetDateTime.now(ZoneOffset.UTC));
                outbox.setError(null);
                outboxMessageRepository.save(outbox);

                log.info("Published outbox message {} ({}) to RabbitMQ.", outbox.getId(), outbox.getEventType());
            } catch (Exception ex) {
                String error = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                if (error.length() > 2000) {
                    error = error.substring(0, 2000);
                }

                outbox.setRetryCount(outbox.getRetryCount() + 1);
                outbox.setError(error);
                outboxMessageRepository.save(outbox);

                log.warn("Failed to publish outbox message {}. RetryCount={}", outbox.getId(), outbox.getRetryCount(), ex);
                break;
            }
        }
    }
}
