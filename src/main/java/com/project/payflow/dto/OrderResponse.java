package com.project.payflow.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.enums.OrderStatus;

public record OrderResponse(
    UUID id,
    UUID userId,
    String description,
    BigDecimal amount,
    OrderStatus status,
    Instant createdAt,
    String receiptUrl
) {

    public static OrderResponse fromEntity(Order order){
        String url = (order.getReceipts() != null) ? order.getReceipts().getFile_url() : null; 
        return new OrderResponse(
            order.getId(),
            order.getUser().getId(), 
            order.getDescription(),
            order.getAmount(),
            order.getStatus(), 
            order.getCreated_at(),
            url
        ); 
    }
}
    

