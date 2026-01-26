package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.*;
import br.com.safeyou.backend.dto.AdminDashboardDTOs.UserProfileDTO;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<User> getMe(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.getUserById(user.getId()));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileDTO> getMyProfile(@AuthenticationPrincipal User user) {
        User fullUser = userService.getUserById(user.getId());
        
        UserProfileDTO profileDTO = new UserProfileDTO(
            fullUser.getId(),
            fullUser.getNome(),
            fullUser.getEmail(),
            fullUser.getCpf(),
            fullUser.getTelefone(), // WhatsApp
            fullUser.getRoles().stream().map(Enum::name).collect(Collectors.toList()),
            fullUser.isTwoFactorEnabled()
        );
        return ResponseEntity.ok(profileDTO);
    }

    @PutMapping("/me")
    public ResponseEntity<User> updateProfile(@AuthenticationPrincipal User user, @RequestBody UpdateProfileDTO data) {
        User updated = userService.updateProfile(user, data);
        return ResponseEntity.ok(updated);
    }
    
    @PutMapping("/profile")
    public ResponseEntity<Void> updateAdminProfile(@AuthenticationPrincipal User user, @RequestBody UserProfileDTO data) {
        // CORREÇÃO: Agora passamos os 8 argumentos exigidos pelo novo DTO
        UpdateProfileDTO updateData = new UpdateProfileDTO(
            data.name(),
            data.email(),
            data.cpf(),
            data.whatsapp(),
            null, // nascimento (não vem desse form)
            null, // fotoBase64 (não vem desse form)
            null, // roles (não atualiza roles por aqui por segurança)
            data.is2FAEnabled() // 2FA (vem do toggle do front)
        );
        userService.updateProfile(user, updateData);
        return ResponseEntity.ok().build();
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