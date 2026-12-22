package com.orderflow.contracts;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record OrderResponse (
        UUID id,
        UUID customerId,
        BigDecimal totalAmount,
        String status,
        OffsetDateTime createdAt
){
}
