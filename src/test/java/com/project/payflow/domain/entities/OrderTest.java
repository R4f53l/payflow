package com.project.payflow.domain.entities;

import com.project.payflow.domain.entities.enums.OrderStatus;
import com.project.payflow.exceptions.BusinessException;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;



public class OrderTest {
    private Order createOrderWithStatus(OrderStatus status){
        User fakeUser = new User(); 
        return new Order(null, fakeUser, "Pedido teste", new BigDecimal("100.00"), status, Instant.now(), null); 
    }

    //aqui testaremos todos os estados possiveis

    @Test
    void hasToTransiteFromPendingToProcessing(){
        Order order = createOrderWithStatus(OrderStatus.PENDING); 
        order.markAsProcessing();
        assertEquals(OrderStatus.PROCESSING, order.getStatus()); 
    }

    @Test
    void hasToTransiteFromProcessingToPaid(){
        Order order = createOrderWithStatus(OrderStatus.PROCESSING); 
        order.markAsPaid();
        assertEquals(OrderStatus.PAID, order.getStatus());
    }

    @Test
    void hasToTransiteFromProcessingToFailed(){
        Order order = createOrderWithStatus(OrderStatus.PROCESSING); 
        order.markAsFailed();
        assertEquals(OrderStatus.FAILED, order.getStatus());
    }

    @Test
    void hasToTransiteFromFailedToProcessing(){
        Order order = createOrderWithStatus(OrderStatus.FAILED); 
        order.markAsProcessing();
        assertEquals(OrderStatus.PROCESSING, order.getStatus());
    }

    @Test
    void hasNotToTransiteFromPendingToPaid(){
        Order order = createOrderWithStatus(OrderStatus.PENDING);         
        assertThrows(BusinessException.class, order::markAsPaid); 
    }

    @Test
    void hasNotToChangePaidOrder(){
        Order order = createOrderWithStatus(OrderStatus.PAID);         
        assertThrows(BusinessException.class, order::markAsFailed);
        assertThrows(BusinessException.class, order::markAsProcessing);        
    }

    @Test 
    void hasNotReprocessOrderAlreadyInProcessing(){
        Order order = createOrderWithStatus(OrderStatus.PROCESSING); 
        assertThrows(BusinessException.class, order::markAsProcessing); 
    }
    

    


}
