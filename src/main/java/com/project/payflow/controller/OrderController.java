package com.project.payflow.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.payflow.domain.entities.User;
import com.project.payflow.dto.OrderRequest;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.dto.ReceiptResponse;
import com.project.payflow.service.OrderService;
import com.project.payflow.service.PaymentService;

import com.project.payflow.service.ReceiptService;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import jakarta.validation.Valid;


@RestController 
@RequestMapping("/api/orders")
public class OrderController {
    
    private PaymentService paymentService;
    private OrderService orderService; 
    private ReceiptService receiptService;
    
    public OrderController (OrderService orderService, PaymentService paymentService, ReceiptService receiptService){
        this.orderService = orderService; 
        this.paymentService = paymentService;
        this.receiptService = receiptService; 
    }

    @PostMapping()
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody OrderRequest order, @AuthenticationPrincipal User authenticatedUser){

        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.create(order, authenticatedUser));

    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(@PathVariable UUID id, @AuthenticationPrincipal User userAuthenticaded){
        return ResponseEntity.ok().body(orderService.findById(id, userAuthenticaded)); 
    }

    @GetMapping("/users/{user_id}")
    public ResponseEntity<List<OrderResponse>> findByUserId(@PathVariable UUID user_id, @AuthenticationPrincipal User userAuthenticaded){
        return ResponseEntity.ok().body(orderService.findByUserId(user_id, userAuthenticaded)); 
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderResponse> pay(@PathVariable UUID id, @AuthenticationPrincipal User userAuthenticaded, @RequestHeader("Idempotency-Key")String idempotencyKey){
        return ResponseEntity.ok(paymentService.pay(id, userAuthenticaded, idempotencyKey));
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<ReceiptResponse> findReceipt(@PathVariable UUID id, @AuthenticationPrincipal User userAuthenticaded){
        return ResponseEntity.ok(receiptService.findByOrderId(id, userAuthenticaded)); 
    }
}
