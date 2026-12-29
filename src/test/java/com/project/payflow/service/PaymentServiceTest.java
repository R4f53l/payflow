package com.project.payflow.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.project.payflow.exceptions.ConflictException;
import com.project.payflow.domain.entities.IdempotencyRecord;
import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.User;
import com.project.payflow.domain.entities.enums.IdempotencyStatus;
import com.project.payflow.domain.entities.enums.OrderStatus;
import com.project.payflow.domain.entities.enums.UserRole;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.events.PaymentApprovedEvent;
import com.project.payflow.exceptions.BusinessException;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.IdempotencyRepository;
import com.project.payflow.repository.OrderRepository;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private IdempotencyRepository idempotencyRepository; 
    @Mock
    private TransactionTemplate transactionTemplate; 
    @Mock 
    private ApplicationEventPublisher applicationEventPublisher; 
    @Spy
    private ObjectMapper objectMapper = JsonMapper.builder().build();
    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {        
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });
    }

    @Test
    void shouldPayOrderSucessfullyAndPublishEvent(){
        //1.arranjo: teremos tudo o necessário para fazer a simulacao de um usuário pagar um pedido com sucesso, ou seja: 
        //um user, um pedido e um idempotencyrecord.
        UUID userId = UUID.randomUUID(); 
        UUID orderId = UUID.randomUUID(); 
        UUID recordId = UUID.randomUUID(); 
        String key = "key-1";
        User user = new User(userId, "Emanu", "emanu@email.com", "hash", UserRole.ROLE_USER, Instant.now());
        Order order = new Order(orderId, user, "Notebook", new BigDecimal("3500.00"),
                OrderStatus.PENDING, Instant.now(), Instant.now());        
        IdempotencyRecord savedRecord = new IdempotencyRecord(key, user, orderId);
        ReflectionTestUtils.setField(savedRecord, "id", recordId);

        when(idempotencyRepository.findByIdempotencyKeyAndUserId(key, userId)).thenReturn(Optional.empty()); 
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(idempotencyRepository.save(any(IdempotencyRecord.class))).thenReturn(savedRecord);
        when(idempotencyRepository.findById(recordId)).thenReturn(Optional.of(savedRecord));

        //2. ação: definidos os roteiros, agora iremos executar o método que estamos testando (pay de PaymentService, nesse caso)

        OrderResponse orderResponse = paymentService.pay(orderId, user, key); 

        //3. verificacao
        assertEquals(OrderStatus.PAID, orderResponse.status());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(IdempotencyStatus.COMPLETED, savedRecord.getStatus());

        verify(applicationEventPublisher).publishEvent(any(PaymentApprovedEvent.class));        
    }

    
    @Test
    void shouldReturnAnswerInCacheWhenKeyIsAlreadyCompleted(){
        String key = "key-1"; 
        UUID userId = UUID.randomUUID(); 
        UUID orderId = UUID.randomUUID();
        User user = new User(userId, "Emanu", "emanu@email.com", "hash", UserRole.ROLE_USER, Instant.now());
        IdempotencyRecord record = new IdempotencyRecord(key, user, orderId); 

        OrderResponse expectedResponse = new OrderResponse(
            orderId,
            userId,
            "Notebook",
            new BigDecimal("100.00"),
            OrderStatus.PAID,
            Instant.now()
        );        

        record.markCompleted(200, objectMapper.writeValueAsString(expectedResponse));

        when(idempotencyRepository.findByIdempotencyKeyAndUserId(key, userId)).thenReturn(Optional.of(record));  

        OrderResponse orderResponse = paymentService.pay(orderId, user, key); 

        assertEquals(expectedResponse, orderResponse); 
        verifyNoInteractions(orderRepository, applicationEventPublisher);
    }

    @Test
    void shouldThrowBusinessExceptionWhenKeyIsAlreadyInUse(){
        String key = "key-1"; 
        UUID userId = UUID.randomUUID(); 
        UUID orderId = UUID.randomUUID();
        UUID anotherOrderId = UUID.randomUUID(); 
        User user = new User(userId, "Emanu", "emanu@email.com", "hash", UserRole.ROLE_USER, Instant.now());
        IdempotencyRecord existing = new IdempotencyRecord("key-1", user, orderId);       

        when(idempotencyRepository.findByIdempotencyKeyAndUserId(key, userId)).thenReturn(Optional.of(existing));

        assertThrows(BusinessException.class, () -> paymentService.pay(anotherOrderId, user, key)); 
        verifyNoInteractions(orderRepository, applicationEventPublisher);
    }

    @Test
    void shouldThrowConflictExceptionWhenOrderIsAlreadyInProcessing(){
        String key = "key-1"; 
        UUID userId = UUID.randomUUID(); 
        UUID orderId = UUID.randomUUID();       
        User user = new User(userId, "Emanu", "emanu@email.com", "hash", UserRole.ROLE_USER, Instant.now());
        IdempotencyRecord record = new IdempotencyRecord(key, user, orderId); 
        when(idempotencyRepository.findByIdempotencyKeyAndUserId(key, userId)).thenReturn(Optional.of(record)); 
        assertThrows(ConflictException.class, () -> paymentService.pay(orderId, user, key)); 
        verifyNoInteractions(orderRepository, applicationEventPublisher);
    }

    @Test
    void shouldThrowResourceNotFoundExceptionWhenOrderBelongsToAnotherUser(){
        String key = "key-1"; 
        UUID userId = UUID.randomUUID(); 
        UUID orderId = UUID.randomUUID();     
        UUID newUserId = UUID.randomUUID();   
        User user = new User(userId, "Emanu", "emanu@email.com", "hash", UserRole.ROLE_USER, Instant.now());
        User anotherUser =  new User(newUserId, "rafa", "rafa@email.com", "hash2", UserRole.ROLE_USER, Instant.now());
        Order order = new Order(orderId, user, "Notebook", new BigDecimal("3500.00"),
                OrderStatus.PENDING, Instant.now(), Instant.now());
              
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order)); 

        assertThrows(ResourceNotFoundException.class, () -> paymentService.pay(orderId, anotherUser, key));
        verifyNoInteractions(applicationEventPublisher);

    }
    

}
