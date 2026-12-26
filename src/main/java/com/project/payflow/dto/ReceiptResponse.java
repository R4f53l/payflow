package com.project.payflow.dto;

import java.time.Instant;
import java.util.UUID;

import com.project.payflow.domain.entities.Receipt;

public record ReceiptResponse(
    UUID id, 
    UUID orderId,
    String s3Key,
    String fileUrl, 
    Instant generatedAt
){
    public static ReceiptResponse fromEntity(Receipt receipt){
        return new ReceiptResponse(receipt.getId(), receipt.getOrder().getId(), receipt.getS3Key(), receipt.getFileUrl(), receipt.getGeneratedAt()); 
    }   
}
