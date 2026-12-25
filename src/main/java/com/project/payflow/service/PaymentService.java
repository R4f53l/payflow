package com.project.payflow.service;


import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;


import tools.jackson.databind.ObjectMapper;
import com.project.payflow.domain.entities.IdempotencyRecord;
import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.User;
import com.project.payflow.domain.entities.enums.IdempotencyStatus;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.events.PaymentApprovedEvent;
import com.project.payflow.exceptions.BusinessException;
import com.project.payflow.exceptions.ConflictException;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.IdempotencyRepository;
import com.project.payflow.repository.OrderRepository;

@Service
public class PaymentService {
    private final OrderRepository orderRepository; 
    private final IdempotencyRepository idempotencyRepository; 
    private final TransactionTemplate transactionTemplate; 
    private final ObjectMapper objectMapper; 
    private final ApplicationEventPublisher applicationEventPublisher;

    public PaymentService (OrderRepository orderRepository, IdempotencyRepository idempotencyRepository, TransactionTemplate transactionTemplate, ObjectMapper objectMapper, ApplicationEventPublisher applicationEventPublisher){
        this.orderRepository = orderRepository; 
        this.idempotencyRepository = idempotencyRepository; 
        this.objectMapper = objectMapper; 
        this.transactionTemplate = transactionTemplate;         
        this.applicationEventPublisher = applicationEventPublisher; 
    }

    private record Phase1Result(OrderResponse cachedResponse, UUID recordId){}

    private boolean processPaymentWithGateway(UUID orderId){
        return true;
    }

    public OrderResponse pay(UUID orderId, User authenticadedUser, String idempotencyKey){

        if(idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100){
            throw new BusinessException("Idempotency-Key invalida ou ausente"); 
        }

        //fase 1
        Phase1Result result = transactionTemplate.execute(status -> {
            Optional<IdempotencyRecord> existing = idempotencyRepository.findByIdempotencyKeyAndUserId(idempotencyKey, authenticadedUser.getId()); 
            if(existing.isPresent()){
                IdempotencyRecord record = existing.get(); 
                if(!Objects.equals(record.getOrderId(), orderId)){ 
                    throw new BusinessException("Idempotency-Key já utilizada!"); 
                }
                if(record.getStatus() == IdempotencyStatus.COMPLETED){  
                    OrderResponse cached = objectMapper.readValue(record.getResponseBody(), OrderResponse.class);                
                    return new Phase1Result(cached, null); 
                }
                else if(record.getStatus() == IdempotencyStatus.FAILED){
                    throw new BusinessException("Falha ao processar o pedido"); 
                }
                else{
                    throw new ConflictException("Pedido já em processamento");
                }                
            }           
            
            Order order = orderRepository.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado"));
            
            if(!Objects.equals(order.getUser().getId(), authenticadedUser.getId())){
                throw new ResourceNotFoundException("Pedido nao encontrado"); 
            }

            order.markAsProcessing(); 

            IdempotencyRecord savedRecord = idempotencyRepository.save(new IdempotencyRecord(idempotencyKey, authenticadedUser, orderId));

            return new Phase1Result(null, savedRecord.getId());            
            
        });

        if(result.cachedResponse() != null){
            return result.cachedResponse(); 
        }

        //fase 2
        boolean approved; 
        try{
            approved = processPaymentWithGateway(orderId);
        }catch(Exception e){
            approved = false;
        }

        //fase 3
        if(approved){
            return transactionTemplate.execute(status -> {
                Order order = orderRepository.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado")); 
                IdempotencyRecord record = idempotencyRepository.findById(result.recordId()).orElseThrow(() -> new ResourceNotFoundException("Idempotency-Key nao encontrado")); 
                order.markAsPaid();
                orderRepository.save(order);
                OrderResponse orderResponse = OrderResponse.fromEntity(order); 
                record.markCompleted(200, objectMapper.writeValueAsString(orderResponse));
                idempotencyRepository.save(record);
                applicationEventPublisher.publishEvent(new PaymentApprovedEvent(orderId, record.getUser().getId(), order.getDescription(), order.getAmount(), order.getUpdatedAt()));
                return orderResponse;
            });            
        }
        else{
            transactionTemplate.executeWithoutResult(status -> {
                Order order = orderRepository.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado")); 
                IdempotencyRecord record = idempotencyRepository.findById(result.recordId()).orElseThrow(() -> new ResourceNotFoundException("Idempotency-Key nao encontrado")); 
                order.markAsFailed(); orderRepository.save(order);
                record.markFailed(422, "{\"message\":\"Pagamento recusado pelo gateway\"}");
                idempotencyRepository.save(record);                
            });
            throw new BusinessException("Pagamento recusado pelo gateway");
        }

        
    }


    
}
