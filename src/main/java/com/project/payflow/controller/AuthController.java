package com.project.payflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.payflow.domain.entities.User;
import com.project.payflow.dto.LoginRequest;
import com.project.payflow.dto.LoginResponse;
import com.project.payflow.security.TokenService;

import jakarta.validation.Valid;

@RestController 
@RequestMapping("/api/auth")
public class AuthController {
    private final TokenService tokenService; 
    private final AuthenticationManager authenticationManager; 

    public AuthController(TokenService tokenService, AuthenticationManager authenticationManager){
        this.tokenService = tokenService; 
        this.authenticationManager = authenticationManager; 
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request){
        var credentials = new UsernamePasswordAuthenticationToken(request.email(), request.password()); 

        var auth = authenticationManager.authenticate(credentials);

        User user_a = (User) auth.getPrincipal(); 
        String token = tokenService.generateToken(user_a); 

        return ResponseEntity.ok().body(new LoginResponse(token)); 
    }

}
