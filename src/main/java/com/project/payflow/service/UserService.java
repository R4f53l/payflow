package com.project.payflow.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.payflow.domain.entities.User;
import com.project.payflow.domain.entities.enums.UserRole;
import com.project.payflow.dto.UserRequest;
import com.project.payflow.dto.UserResponse;
import com.project.payflow.exceptions.BusinessException;
import com.project.payflow.exceptions.ForbiddenException;
import com.project.payflow.exceptions.ResourceNotFoundException;
import com.project.payflow.repository.UserRepository;


@Service 
public class UserService {

    private final UserRepository repository; 
    private final PasswordEncoder passwordEncoder; 

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder){
        this.repository = repository; 
        this.passwordEncoder = passwordEncoder; 
    }

    @Transactional 
    public UserResponse create(UserRequest user){ 
        if(repository.existsByEmail(user.email())){
            throw new BusinessException("Já existe um usuário com esse email"); 
        } 
        User u = new User(null, user.name(), user.email(), passwordEncoder.encode(user.password()), UserRole.ROLE_USER, Instant.now());        
        return UserResponse.fromEntity(repository.save(u));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(){
        List<UserResponse> allUsers = repository.findAll().stream().map(UserResponse::fromEntity).toList(); 
        return allUsers;
    }

    @Transactional(readOnly = true)
    public UserResponse findById(UUID id, User user){
        if(user.getRole() != UserRole.ROLE_ADMIN && !Objects.equals(id, user.getId())){
            throw new ForbiddenException("Sem permissao"); 
        }
        User u = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado")); 
        return UserResponse.fromEntity(u); 
    }  
    
}
