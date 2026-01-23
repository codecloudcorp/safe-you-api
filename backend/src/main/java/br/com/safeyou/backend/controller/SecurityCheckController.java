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
@RequestMapping("/api/seguranca") // Mantido como estava antes
@RequiredArgsConstructor
public class SecurityCheckController {

    private final DataJudService dataJudService;
    private final ObjectMapper objectMapper;

    // CONSULTA (Mantido GET para compatibilidade ou mudado para POST se preferir payload)
    // Vou deixar POST pois é mais seguro para enviar dados sensíveis no corpo
    @PostMapping("/consultar") 
    public ResponseEntity<RelatorioJudicialDTO> consultarAntecedentes(@RequestBody Map<String, String> payload) {
        String termo = payload.get("termo");
        boolean isCpf = Boolean.parseBoolean(payload.getOrDefault("isCpf", "false"));
        return ResponseEntity.ok(dataJudService.consultarAntecedentes(termo, isCpf));
    }

    // HISTÓRICO (Endpoint para a Dashboard)
    @GetMapping("/historico")
    public ResponseEntity<List<Map<String, Object>>> getHistory() {
        var historico = dataJudService.buscarHistoricoUsuarioLogado();
        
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