package br.com.safeyou.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SocialLoginDTO(
    @NotBlank(message = "Provider é obrigatório")
    String provider,
    
    @NotBlank(message = "ID Token é obrigatório")
    String idToken,
    
    @Email(message = "E-mail inválido")
    @NotBlank(message = "E-mail é obrigatório")
    String email,
    
    String nome,
    
    String foto
) {}

