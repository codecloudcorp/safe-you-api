package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.RelatorioJudicialDTO;
import br.com.safeyou.backend.service.DataJudService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/seguranca")
@RequiredArgsConstructor
public class SecurityCheckController {

    private final DataJudService dataJudService;
    private final ObjectMapper objectMapper;

    @GetMapping("/antecedentes")
    public ResponseEntity<RelatorioJudicialDTO> consultar(
            @RequestParam String termo, 
            @RequestParam(defaultValue = "false") boolean isCpf) {
        
        return ResponseEntity.ok(dataJudService.consultarAntecedentes(termo, isCpf));
    }

    // Endpoint NOVO para o Histórico
    @GetMapping("/historico")
    public ResponseEntity<List<Map<String, Object>>> meuHistorico() {
        var historico = dataJudService.buscarHistoricoUsuarioLogado();
        
        // Mapeia para um formato amigável para o frontend
        List<Map<String, Object>> response = historico.stream().map(h -> {
            List<String> detalhesLista = List.of();
            try {
                if(h.getDetalhesJson() != null) {
                    detalhesLista = objectMapper.readValue(h.getDetalhesJson(), new TypeReference<List<String>>(){});
                }
            } catch (Exception e) {}

            return Map.of(
                "id", h.getId(),
                "termoPesquisado", h.getTermoPesquisado(),
                "risco", h.getRiscoIdentificado(),
                "resumo", h.getResumoResultado(),
                "dataConsulta", h.getDataConsulta(),
                "detalhes", detalhesLista
            );
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }
}