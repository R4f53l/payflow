package com.project.payflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequest(
    @NotBlank(message = "Um nome eh obrigatorio")
    String name, 
    @Email(message = "formato de email invalido")
    @NotBlank(message = "Um email eh obrigatorio")
    String email, 
    @NotBlank(message = "uma senha eh obrigatoria")
    @Size(min = 6, message = "A senha precisa ter no minimo 6 caracteres")
    String password
){}

