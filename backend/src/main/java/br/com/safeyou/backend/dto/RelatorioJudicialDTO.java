package br.com.safeyou.backend.dto;

import br.com.safeyou.backend.enums.NivelRisco;
import java.util.List;

public record RelatorioJudicialDTO(NivelRisco risco, String resumo, List<String> detalhes) {}