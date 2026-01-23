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

import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<User> getMe(@AuthenticationPrincipal User user) {
        User fullUser = userService.getUserById(user.getId());
        return ResponseEntity.ok(fullUser);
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

    // --- NOVO: Endpoint para o App enviar localização ---
    @PatchMapping("/me/location")
    public ResponseEntity<?> updateLocation(@AuthenticationPrincipal User user, @RequestBody Map<String, Double> coords) {
        Double lat = coords.get("lat");
        Double lng = coords.get("lng");
        
        if (lat != null && lng != null) {
            userService.updateLocation(user, lat, lng);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.badRequest().build();
    }
}