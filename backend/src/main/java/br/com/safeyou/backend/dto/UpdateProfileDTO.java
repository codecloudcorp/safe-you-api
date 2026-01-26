package br.com.safeyou.backend.dto;

import java.time.LocalDate;
import java.util.List;

public record UpdateProfileDTO(
    String nome,
    String email,
    String cpf,
    String telefone,
    LocalDate nascimento,
    String fotoBase64,
    // Novos campos adicionados para o Admin Dashboard funcionar completo
    List<String> roles,
    Boolean is2FAEnabled
) {}