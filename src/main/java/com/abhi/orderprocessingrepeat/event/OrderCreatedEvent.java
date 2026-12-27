package com.abhi.orderprocessingrepeat.event;

import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(UUID eventId, Long id, String product, BigDecimal amount, Status status, Instant createdAt, Instant updatedAt) {
    public static OrderCreatedEvent from(Order order){
        return new OrderCreatedEvent(UUID.randomUUID(), order.getId(), order.getProduct(), order.getAmount(), order.getStatus(),order.getCreatedAt(),order.getUpdatedAt());
    }
}
