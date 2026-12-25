package com.project.payflow.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentApprovedEvent(
    UUID orderId, 
    UUID userId, 
    String description, 
    BigDecimal amount, 
    Instant paidAt
){
    
}
