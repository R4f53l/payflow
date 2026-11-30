package com.project.payflow.repository;


import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.payflow.domain.entities.Order;
import com.project.payflow.domain.entities.Receipts;

public interface ReceiptsRepository extends JpaRepository<Receipts, UUID> {
    Optional<Order> findByOrderId(UUID order); 
}
