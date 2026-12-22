package com.orderflow.contracts;

public class OrderMessagingConstants {

    public static final String EXCHANGE_NAME = "orders.exchange";
    public static final String ORDER_CREATED_ROUTING_KEY = "orders.created";
    public static final String ORDER_CREATED_QUEUE = "orders.created.queue";
    public static final String ORDER_CREATED_DLQ = "orders.created.dlq";

    private OrderMessagingConstants() {
    }
}
