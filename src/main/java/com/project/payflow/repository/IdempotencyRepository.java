package com.project.payflow.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.payflow.domain.entities.IdempotencyRecord;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, UUID>{

    Optional<IdempotencyRecord> findByIdempotencyKeyAndUserId(String idempotencyKey, UUID userId);
    
} 
