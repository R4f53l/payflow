package com.project.payflow.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.project.payflow.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SecurityFilter extends OncePerRequestFilter {
    private final TokenService tokenService; 
    private final UserRepository userRepository; 

    public SecurityFilter(TokenService tokenService, UserRepository userRepository){
        this.tokenService = tokenService; 
        this.userRepository = userRepository; 
    }

    //essa classe recebe o token da requisição http e o verifica 

    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException{
        String token = recoverToken(request); 

        if(token != null){
            String email = tokenService.validateToken(token); 
            if(!email.isEmpty()){
                userRepository.findByEmail(email).ifPresent(user -> {
                    var authentication = new UsernamePasswordAuthenticationToken(user, token, user.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
            }
        }
        filterChain.doFilter(request, response);
    }

    private String recoverToken(HttpServletRequest request){
        String authHeader = request.getHeader("Authorization"); 
        if(authHeader == null || !authHeader.startsWith("Bearer ")){
            return null; 
        }
        return authHeader.substring(7); 
    }
}
