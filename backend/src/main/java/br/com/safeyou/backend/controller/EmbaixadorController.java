package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.EmbaixadorDashboardDTO;
import br.com.safeyou.backend.dto.UpdateEmbaixadorDTO;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.service.EmbaixadorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/embaixador")
@RequiredArgsConstructor
public class EmbaixadorController {

    private final EmbaixadorService embaixadorService;

    @GetMapping("/dashboard")
    public ResponseEntity<EmbaixadorDashboardDTO> getDashboard(
            @AuthenticationPrincipal User user,
            @RequestParam(value = "periodo", defaultValue = "MES") String periodo
    ) {
        // Agora passamos o periodo (DIA, SEMANA, MES, ANO) para o serviço
        return ResponseEntity.ok(embaixadorService.getDashboardData(user, periodo));
    }

    @PutMapping("/config")
    public ResponseEntity<Void> updateConfig(@AuthenticationPrincipal User user, @RequestBody UpdateEmbaixadorDTO data) {
        embaixadorService.updateConfig(user, data);
        return ResponseEntity.ok().build();
    }
}