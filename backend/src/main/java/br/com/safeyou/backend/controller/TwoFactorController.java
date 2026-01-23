package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import br.com.safeyou.backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller para gerenciamento de Autenticação em Duas Etapas (2FA).
 * Responsável por gerar o segredo, QR Code e validar a ativação.
 */
@RestController
@RequestMapping("/api/2fa")
@RequiredArgsConstructor
public class TwoFactorController {

    private final AuthService authService;
    private final UserRepository userRepository;

    /**
     * Gera um segredo TOTP e o QR Code correspondente para o usuário logado.
     */
    @PostMapping("/setup")
    public ResponseEntity<?> setup() throws Exception {
        // Recupera o email do usuário autenticado via Token JWT
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        
        // CORREÇÃO: Usa .orElse(null) para converter Optional<User> em User
        User user = userRepository.findByEmail(email).orElse(null);
        
        if (user == null) {
            return ResponseEntity.badRequest().body("Usuário não encontrado");
        }

        String secret = authService.generate2FASecret(user);
        String qrCode = authService.getQrCode(user);

        return ResponseEntity.ok(Map.of(
            "secret", secret, 
            "qrCode", qrCode
        ));
    }

    /**
     * Valida o primeiro código gerado pelo aplicativo para ativar definitivamente o 2FA.
     */
    @PostMapping("/activate")
    public ResponseEntity<?> activate(@RequestBody Map<String, String> body) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        
        // CORREÇÃO: Usa .orElse(null) para converter Optional<User> em User
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            return ResponseEntity.badRequest().body("Usuário não encontrado");
        }

        try {
            authService.verifyAndActivate2FA(user, body.get("code"));
            return ResponseEntity.ok("Protocolo 2FA ativado com sucesso.");
        } catch (Exception e) {
            return ResponseEntity.status(403).body("Código de verificação inválido.");
        }
    }
}