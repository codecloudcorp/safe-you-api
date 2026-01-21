package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.RelatorioJudicialDTO;
import br.com.safeyou.backend.service.DataJudService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seguranca")
@RequiredArgsConstructor
public class SecurityCheckController {

    private final DataJudService dataJudService;

    @GetMapping("/antecedentes")
    public ResponseEntity<RelatorioJudicialDTO> consultar(
            @RequestParam String termo, 
            @RequestParam(defaultValue = "false") boolean isCpf) {
        
        return ResponseEntity.ok(dataJudService.consultarAntecedentes(termo, isCpf));
    }
}