package com.orderflow.notification;

import com.orderflow.contracts.OrderMessagingConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public DirectExchange ordersExchange() {
        return new DirectExchange(OrderMessagingConstants.EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue orderCreatedQueue() {
        return new Queue(OrderMessagingConstants.ORDER_CREATED_QUEUE, true);
    }

    @Bean
    public Queue orderCreatedDlq() {
        return new Queue(OrderMessagingConstants.ORDER_CREATED_DLQ, true);
    }

    @Bean
    public Binding orderCreatedBinding(Queue orderCreatedQueue, DirectExchange ordersExchange) {
        return BindingBuilder.bind(orderCreatedQueue)
                .to(ordersExchange)
                .with(OrderMessagingConstants.ORDER_CREATED_ROUTING_KEY);
    }
}
