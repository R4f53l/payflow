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
import com.project.payflow.dto.UserRequest;
import com.project.payflow.dto.UserResponse;
import com.project.payflow.service.UserService;

import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

@RestController 
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService){
        this.userService = userService; 
    }

    @PostMapping()
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest user){
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(user));
    }

    @GetMapping()
    public ResponseEntity<List<UserResponse>> getUsers(){
        return ResponseEntity.ok().body(userService.findAll()); 
    }    

    @GetMapping(value = "/{id}")
    public ResponseEntity<UserResponse> findById(@PathVariable UUID id, @AuthenticationPrincipal User userAuthenticaded){
        return ResponseEntity.ok().body(userService.findById(id, userAuthenticaded));
    }

}
