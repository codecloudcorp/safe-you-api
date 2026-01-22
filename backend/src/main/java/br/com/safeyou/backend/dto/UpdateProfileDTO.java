package br.com.safeyou.backend.dto;

import java.time.LocalDate;

public record UpdateProfileDTO(
    String nome,
    String email,
    String telefone,
    LocalDate nascimento,
    String fotoBase64 // Opcional: para receber a imagem
) {}