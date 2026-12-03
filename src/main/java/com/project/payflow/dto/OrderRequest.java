package com.project.payflow.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequest(
    @NotNull(message = "Id do Usuário eh obrigatorio")
    UUID user_id, 
    @NotBlank (message = "descricao eh obrigatoria")
    String description, 
    @NotNull(message = "Valor do pedido eh obrigatorio")
    @Positive(message = "O valor precisa ser maior que 0")
    BigDecimal amount
){
    
}
