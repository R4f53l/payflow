package com.project.payflow.exceptions;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice 
public class GlobalExceptionHandler {
    
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException e, HttpServletRequest request){
        
        HttpStatus status = HttpStatus.NOT_FOUND;

        ErrorResponse err = new ErrorResponse(
            Instant.now(), 
            status.value(), 
            "Ressource not found", 
            e.getMessage(),
            request.getRequestURI(), 
            null
        ); 

        return ResponseEntity.status(status).body(err); 
    }    

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.UNPROCESSABLE_CONTENT; 
        String msg = "Business Rule Violation"; 
        ErrorResponse err = new ErrorResponse(
            Instant.now(), 
            status.value(), 
            msg, 
            e.getMessage(), 
            request.getRequestURI(),
            null
        ); 
        return ResponseEntity.status(status).body(err); 
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidantion(MethodArgumentNotValidException e, HttpServletRequest request){
        Map<String, String> errors = new HashMap<>(); 

        e.getBindingResult().getFieldErrors().forEach(
            err -> errors.put(err.getField(), err.getDefaultMessage())); 
        
        String msg = "Validation Error!"; 
        HttpStatus status = HttpStatus.BAD_REQUEST; 
        
        ErrorResponse err = new ErrorResponse(
            Instant.now(), 
            status.value(), 
            msg, 
            e.getMessage(), 
            request.getRequestURI(),
            errors
        ); 
        return ResponseEntity.status(status).body(err);        

    }   

}
