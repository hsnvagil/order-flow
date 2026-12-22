package com.orderflow.infrastructure.repository;

import com.orderflow.infrastructure.entity.OutboxMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {
    List<OutboxMessage> findTop20ByProcessedAtIsNullOrderByOccurredAtAsc();
}
