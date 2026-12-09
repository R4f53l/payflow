package com.project.payflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "Email eh obrigatorio!")
    @Email(message = "Formato de Email invalido!")
    String email, 
    @NotBlank(message = "A senha nao pode ser vazia!")
    String password
){}
