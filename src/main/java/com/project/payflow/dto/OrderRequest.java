package com.project.payflow.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequest(    
    @NotBlank (message = "descricao eh obrigatoria")
    String description, 
    @NotNull(message = "Valor do pedido eh obrigatorio")
    @Positive(message = "O valor precisa ser maior que 0")
    @Digits(integer = 8, fraction = 2, message = "valor deve ter até 8 dígitos e 2 casas decimais")
    BigDecimal amount
){
    
}
