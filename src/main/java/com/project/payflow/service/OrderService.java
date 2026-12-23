package com.project.payflow.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.User;
import com.project.payflow.domain.entities.enums.OrderStatus;
import com.project.payflow.domain.entities.enums.UserRole;
import com.project.payflow.dto.OrderRequest;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.exceptions.ForbiddenException;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.OrderRepository;


@Service
public class OrderService {

    private final OrderRepository orderRepository; 

    public OrderService(OrderRepository orderRepository){
        this.orderRepository = orderRepository;
    }

    @Transactional 
    public OrderResponse create(OrderRequest order, User authenticadedUser){                
        Order o = new Order(null, authenticadedUser, order.description(), order.amount(), OrderStatus.PENDING, Instant.now(), Instant.now());
        return OrderResponse.fromEntity(orderRepository.save(o)); 
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(UUID id, User user){
        Order order = orderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pedido nao encontrado como o ID" + id)); 
        if(!Objects.equals(user.getId(), order.getUser().getId())){
            throw new ResourceNotFoundException("Pedido nao encontrado como o ID" + id); 
        }
        return OrderResponse.fromEntity(order); 
    }

    @Transactional (readOnly = true)
    public List<OrderResponse> findByUserId(UUID id, User user){   
        if(user.getRole() != UserRole.ROLE_ADMIN && !Objects.equals(id, user.getId())){
            throw new ForbiddenException("Sem permissao"); 
        }        
        return orderRepository.findByUser_Id(id).stream().map(OrderResponse::fromEntity).toList();
    }


}
