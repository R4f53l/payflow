package com.project.payflow.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.payflow.domain.entities.User;

public interface UserRepository extends JpaRepository<User, UUID>{
    Optional<User> findByEmail(String email); 
    boolean existsByEmail(String email); 
}
