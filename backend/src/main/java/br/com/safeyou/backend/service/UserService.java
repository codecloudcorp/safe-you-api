package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.ActivateAmbassadorDTO;
import br.com.safeyou.backend.dto.AdminDashboardDTOs;
import br.com.safeyou.backend.dto.ChangePasswordDTO;
import br.com.safeyou.backend.dto.UpdateProfileDTO;
import br.com.safeyou.backend.enums.UserRole;
import br.com.safeyou.backend.model.EmbaixadorProfile;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User getUserById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado"));
    }

    @Transactional
    public User updateProfile(User user, UpdateProfileDTO data) {
        if (data.nome() != null && !data.nome().trim().isEmpty()) {
            user.setNome(data.nome());
        }
        
        // --- ATUALIZAÇÃO DE CPF E EMAIL ---
        if (data.email() != null && !data.email().trim().isEmpty()) {
            user.setEmail(data.email());
        }
        if (data.cpf() != null && !data.cpf().trim().isEmpty()) {
            user.setCpf(data.cpf());
        }
        // ----------------------------------
        
        if (data.telefone() != null && !data.telefone().trim().isEmpty()) {
            user.setTelefone(data.telefone());
        }
        if (data.nascimento() != null) {
            user.setNascimento(data.nascimento());
        }
        if (data.fotoBase64() != null && !data.fotoBase64().trim().isEmpty()) {
            user.setFotoBase64(data.fotoBase64());
        }

        // --- ATUALIZAÇÃO DO STATUS 2FA (Para o botão do painel funcionar) ---
        if (data.is2FAEnabled() != null) {
            user.setTwoFactorEnabled(data.is2FAEnabled());
        }
        // --------------------------------------------------------------------

        return userRepository.save(user);
    }
    
    public AdminDashboardDTOs.UserProfileDTO getUserProfile(String userId) {
        User user = getUserById(userId);

        return new AdminDashboardDTOs.UserProfileDTO(
                user.getId(),
                user.getNome(),
                user.getEmail(),
                user.getCpf(),
                user.getTelefone(),
                user.getRoles().stream().map(Enum::name).toList(),
                user.isTwoFactorEnabled()
        );
    }

    @Transactional
    public void changePassword(User user, ChangePasswordDTO data) {
        if (!passwordEncoder.matches(data.currentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Senha atual incorreta.");
        }
        if (!data.newPassword().equals(data.confirmPassword())) {
            throw new IllegalArgumentException("As novas senhas não coincidem.");
        }
        user.setPassword(passwordEncoder.encode(data.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void activateAmbassador(User user, ActivateAmbassadorDTO data) {
        if (user.getRoles().contains(UserRole.EMBAIXADOR)) {
            throw new IllegalArgumentException("Você já é uma embaixadora.");
        }
        
        user.getRoles().add(UserRole.EMBAIXADOR);
        
        EmbaixadorProfile profile = new EmbaixadorProfile();
        profile.setUser(user);
        profile.setChavePix(data.pixKey());
        
        String codigo = (data.referralCode() != null && !data.referralCode().isEmpty()) 
                        ? data.referralCode().toUpperCase() 
                        : generateCode(user.getNome());
                        
        profile.setCodigoAfiliado(codigo);
        user.setEmbaixadorProfile(profile);

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("O código de indicação já está em uso.");
        }
    }
    
    public void updateLocation(User user, Double lat, Double lng) {
        user.setLastLatitude(lat);
        user.setLastLongitude(lng);
        user.setLastLocationTime(LocalDateTime.now());
        userRepository.save(user);
    }

    private String generateCode(String nome) {
        String prefix = nome.length() >= 3 ? nome.substring(0, 3).toUpperCase() : "USER";
        return prefix + (int)(Math.random() * 1000);
    }
}