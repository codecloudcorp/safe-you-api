package br.com.safeyou.backend.dto;

public record TwoFactorResponseDTO(
    String secret,
    String qrCodeUri
) {}