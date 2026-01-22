package br.com.safeyou.backend.dto;

import java.time.LocalDate;

public record ActivateAmbassadorDTO(
    String pixKey,
    String referralCode // Opcional, se ela quiser personalizar
) {}