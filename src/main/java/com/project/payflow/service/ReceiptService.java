package com.project.payflow.service;


import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.Receipt;
import com.project.payflow.domain.entities.User;
import com.project.payflow.dto.ReceiptResponse;
import com.project.payflow.events.PaymentApprovedEvent;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.OrderRepository;
import com.project.payflow.repository.ReceiptRepository;

import io.awspring.cloud.s3.ObjectMetadata;
import io.awspring.cloud.s3.S3Resource;
import io.awspring.cloud.s3.S3Template;
import org.springframework.transaction.annotation.Transactional;


@Service
public class ReceiptService {
    private final ReceiptRepository receiptRepository; 
    private final OrderRepository orderRepository;
    private final S3Template s3Template; 
    private final String bucketName;    

    public ReceiptService(ReceiptRepository receiptRepository, OrderRepository orderRepository, S3Template s3Template,
        @Value("${payflow.aws.s3.receipts-bucket}") String bucketName)
    {
        this.receiptRepository = receiptRepository; 
        this.orderRepository = orderRepository; 
        this.s3Template = s3Template; 
        this.bucketName = bucketName; 
    }

    private final Logger log = LoggerFactory.getLogger(ReceiptService.class);

    public void generateReceipt(PaymentApprovedEvent event){
        if(receiptRepository.findByOrderId(event.orderId()).isPresent()){
            log.info("Já existe um recibo para esse pedido {}", event.orderId());
            return; 
        }
        
        Order order = orderRepository.findById(event.orderId()).orElseThrow(() -> new ResourceNotFoundException("Pedido não existe"));
        
        
        String content = String.format(
            """
            COMPROVANTE DE PAGAMENTO 

            Pedido ID: %s
            Data do pagamento: %s
            Descrição: %s
            Valor: %s

            """, order.getId(), event.paidAt(), order.getDescription(), order.getAmount()
        );
        
        byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8); 
        ObjectMetadata metadata = ObjectMetadata.builder().contentType("text/plain; charset=UTF-8").build(); 

        String s3Key = "receipts/" + order.getId() + ".txt";
        
        S3Resource uploaded = s3Template.upload(bucketName, s3Key, new ByteArrayInputStream(contentBytes), metadata);

        String fileUrl; 
        try{
            fileUrl = uploaded.getURL().toString();
        }catch(IOException e){
            throw new UncheckedIOException("Erro ao obter URL do comprovante no S3", e);
        }

        receiptRepository.save(new Receipt(null, order, s3Key, fileUrl, Instant.now()));
        log.info("Comprovante gerado e salvo com sucesso para o pedido {} (S3 key: {})", event.orderId(), s3Key);
    }

    @Transactional(readOnly = true)
    public ReceiptResponse findByOrderId(UUID orderId, User authenticadedUser){
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado")); 
        if(!Objects.equals(authenticadedUser.getId(), order.getUser().getId())){
            throw new ResourceNotFoundException("Pedido nao encontrado"); 
        }
        Receipt receipt = receiptRepository.findByOrderId(orderId).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado"));
        return ReceiptResponse.fromEntity(receipt); 
    }

    
}
