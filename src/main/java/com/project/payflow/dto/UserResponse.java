package com.project.payflow.dto;

import java.time.Instant;
import java.util.UUID;

import com.project.payflow.domain.entities.User;
import com.project.payflow.domain.entities.enums.UserRole;

public record UserResponse(
    UUID id, 
    String name, 
    String email, 
    UserRole role, 
    Instant created_at
){
    public static UserResponse fromEntity(User user){
        return new UserResponse(
            user.getId(), 
            user.getName(), 
            user.getEmail(), 
            user.getRole(), 
            user.getCreated_at()
        ); 
    }
}
