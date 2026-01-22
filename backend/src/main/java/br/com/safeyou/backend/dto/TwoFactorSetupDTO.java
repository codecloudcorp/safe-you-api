package br.com.safeyou.backend.dto;

public record TwoFactorSetupDTO(
    String secret,
    String qrCodeImage // Base64 image
) {}