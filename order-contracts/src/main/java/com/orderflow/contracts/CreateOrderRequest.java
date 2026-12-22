package com.orderflow.contracts;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderRequest (
        UUID customerId,
        BigDecimal totalAmount
){}