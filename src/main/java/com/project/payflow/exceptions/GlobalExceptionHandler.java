package com.project.payflow.exceptions;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.apache.catalina.connector.Response;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jmx.export.assembler.MethodNameBasedMBeanInfoAssembler;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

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

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleJsonValidation(HttpMessageNotReadableException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.BAD_REQUEST; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "Json Rule Validation", "Json mal formatado", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err); 
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleIdValidation(MethodArgumentTypeMismatchException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.BAD_REQUEST; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "UUID Rule Validation", "UUID mal formatado", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err); 
    }
    
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleIdempotencyKeyValidation(MissingRequestHeaderException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.BAD_REQUEST; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "idempotency key Rule Validation", "Idempontency key invalida ou ausente", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handlePasswordValidation(AuthenticationException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.UNAUTHORIZED; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "Authentication Rule Validation", "Email ou senha inválidos", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLockValidation(OptimisticLockingFailureException e, HttpServletRequest request){
        HttpStatus status = HttpStatus.CONFLICT; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "Optimistic Lock Rule Validation", "Requisição repetida!", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDuplicatedIdempotencyKey(DataIntegrityViolationException e, HttpServletRequest request){
         HttpStatus status = HttpStatus.CONFLICT; 
        ErrorResponse err = new ErrorResponse(Instant.now(),
         status.value(), "Data Integrity Rule Validation", "Conflito com um registro existente", request.getRequestURI(), null); 
        
        return ResponseEntity.status(status).body(err);
    }
}
