package com.orderflow.infrastructure.repository;

import com.orderflow.infrastructure.entity.InboxMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InboxMessageRepository extends JpaRepository<InboxMessage, UUID> {
}
