package br.com.safeyou.backend.dto;

public record LoginDTO(
    String login, 
    String password, 
    String code2FA,             // Código TOTP
    boolean trustDevice,        // Checkbox "Não pedir por 30 dias"
    String trustedDeviceToken   // Token salvo no localStorage
) {}