package com.project.payflow.security;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.project.payflow.domain.entities.User;

@Service
public class TokenService {
    
    @Value("${api.security.token.secret}")
    private String secret; 

    public String generateToken(User user){
        try{
            Algorithm algorithm = Algorithm.HMAC256(secret); 
            return JWT.create()
            .withIssuer("payflow-api")
            .withSubject(user.getEmail())
            .withClaim("role", user.getRole().name())
            .withExpiresAt(generateExpiresDate())
            .sign(algorithm);
        }catch(JWTCreationException e){
            throw new RuntimeException("Erro ao criar o token jwt!"); 
        }
    }

    public String validateToken(String token){
        try{
            Algorithm algorithm = Algorithm.HMAC256(secret); 
            return JWT.require(algorithm)
            .withIssuer("payflow-api")
            .build()
            .verify(token)
            .getSubject();
        }catch(JWTVerificationException e){
            return ""; 
        }
    }

    public Instant generateExpiresDate(){
        return Instant.now().plusSeconds(7200); 
    }
}
