package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.ActivateAmbassadorDTO;
import br.com.safeyou.backend.dto.ChangePasswordDTO;
import br.com.safeyou.backend.dto.UpdateProfileDTO;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Retorna dados do usuário logado
    @GetMapping("/me")
    public ResponseEntity<User> getMe(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(user);
    }

    @PutMapping("/me")
    public ResponseEntity<User> updateProfile(@AuthenticationPrincipal User user, @RequestBody UpdateProfileDTO data) {
        User updated = userService.updateProfile(user, data);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/me/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal User user, @RequestBody ChangePasswordDTO data) {
        userService.changePassword(user, data);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/me/activate-ambassador")
    public ResponseEntity<Void> activateAmbassador(@AuthenticationPrincipal User user, @RequestBody ActivateAmbassadorDTO data) {
        userService.activateAmbassador(user, data);
        return ResponseEntity.ok().build();
    }
}