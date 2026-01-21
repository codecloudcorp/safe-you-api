package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.LoginDTO;
import br.com.safeyou.backend.dto.RegisterDTO;
import br.com.safeyou.backend.dto.TokenDTO;
import br.com.safeyou.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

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
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciais inválidas");
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterDTO data){
        try {
            TokenDTO token = authService.register(data);
            return ResponseEntity.ok(token);
        } catch (IllegalArgumentException e) {
            // Retorna erro 400 se senhas não baterem ou termos não aceitos
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}