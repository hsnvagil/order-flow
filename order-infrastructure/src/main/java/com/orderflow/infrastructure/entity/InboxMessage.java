package com.orderflow.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "inbox_messages")
public class InboxMessage {

    @Id
    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "processed_at", nullable = false)
    private OffsetDateTime processedAt;

    public InboxMessage() {
    }

    public InboxMessage(UUID messageId, OffsetDateTime processedAt) {
        this.messageId = messageId;
        this.processedAt = processedAt;
    }

    public UUID getMessageId() {
        return messageId;
    }

    public OffsetDateTime getProcessedAt() {
        return processedAt;
    }
}
