package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.LoginDTO;
import br.com.safeyou.backend.dto.RegisterDTO;
import br.com.safeyou.backend.dto.SocialLoginDTO;
import br.com.safeyou.backend.dto.TokenDTO;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginDTO data){
        try {
            TokenDTO tokenDTO = authService.login(data);
            if (tokenDTO.is2faRequired()) {
                return ResponseEntity.status(403).body(tokenDTO);
            }
            return ResponseEntity.ok(tokenDTO);
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterDTO data){
        try {
            TokenDTO token = authService.register(data);
            return ResponseEntity.ok(token);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // --- Endpoints 2FA ---

    @PostMapping("/2fa/setup")
    public ResponseEntity<Map<String, String>> setup2FA(@AuthenticationPrincipal User user) {
        try {
            String secret = authService.generate2FASecret(user);
            String qrCode = authService.getQrCode(user);
            
            Map<String, String> response = new HashMap<>();
            response.put("secret", secret);
            response.put("qrCode", qrCode);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/2fa/activate")
    public ResponseEntity<?> activate2FA(@AuthenticationPrincipal User user, @RequestBody Map<String, String> payload) {
        try {
            String code = payload.get("code");
            authService.verifyAndActivate2FA(user, code);
            return ResponseEntity.ok().build();
        } catch (BadCredentialsException e) {
            return ResponseEntity.badRequest().body("Código incorreto");
        }
    }
    
    @PostMapping("/2fa/disable")
    public ResponseEntity<?> disable2FA(@AuthenticationPrincipal User user) {
        authService.disable2FA(user);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/login-social")
    public ResponseEntity<?> loginSocial(@RequestBody @Valid SocialLoginDTO data) {
        try {
            TokenDTO tokenDTO = authService.loginSocial(data);
            return ResponseEntity.ok(tokenDTO);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erro ao processar login social");
        }
    }
}