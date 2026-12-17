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
import com.project.payflow.dto.OrderRequest;
import com.project.payflow.dto.OrderResponse;
import com.project.payflow.exceptions.BusinessException;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.OrderRepository;
import com.project.payflow.repository.UserRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository; 
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository){
        this.orderRepository = orderRepository;
        this.userRepository = userRepository; 
    }

    @Transactional 
    public OrderResponse create(OrderRequest order, User authenticadedUser){       
        if(!Objects.equals(order.user_id(), authenticadedUser.getId()))
            throw new BusinessException("Ids incompativeis!");         
        Order o = new Order(null, authenticadedUser, order.description(), order.amount(), OrderStatus.PENDING, Instant.now(), Instant.now(), null);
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
        if(!Objects.equals(id, user.getId())){
            throw new ResourceNotFoundException("Usuário sem permissao!"); 
        }
        /*List<Order> l = orderRepository.findByUserId(id); 
        List<OrderResponse> ans = new ArrayList<>(); 
        l.forEach(e -> ans.add(OrderResponse.fromEntity(e)));
        return ans; */
        return orderRepository.findByUser_Id(id).stream().map(OrderResponse::fromEntity).toList();
    }


}
