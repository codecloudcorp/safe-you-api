package br.com.safeyou.backend.dto;

import java.util.List;

public record TokenDTO(
    String token, 
    List<String> roles, 
    boolean is2faRequired,
    String newTrustedDeviceToken // Retorna um novo token se o usuário pediu para confiar
) {}