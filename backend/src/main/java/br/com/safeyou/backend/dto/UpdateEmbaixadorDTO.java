package br.com.safeyou.backend.dto;

import java.math.BigDecimal;

public record UpdateEmbaixadorDTO(
    String chavePix,
    String codigoAfiliado
) {}