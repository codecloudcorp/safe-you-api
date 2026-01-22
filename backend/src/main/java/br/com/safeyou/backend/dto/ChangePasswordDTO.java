package br.com.safeyou.backend.dto;

import java.time.LocalDate;

public record ChangePasswordDTO(
    String currentPassword,
    String newPassword,
    String confirmPassword
) {}

