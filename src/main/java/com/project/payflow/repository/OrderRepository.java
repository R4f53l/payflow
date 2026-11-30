package com.project.payflow.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.payflow.domain.entities.Order;


public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByUser_Id (UUID id); 
}
