package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.ActivateAmbassadorDTO;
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

    public User updateProfile(User user, UpdateProfileDTO data) {
        if (data.nome() != null && !data.nome().trim().isEmpty()) {
            user.setNome(data.nome());
        }
        if (data.telefone() != null && !data.telefone().trim().isEmpty()) {
            user.setTelefone(data.telefone());
        }
        if (data.nascimento() != null) {
            user.setNascimento(data.nascimento());
        }
        if (data.fotoBase64() != null && !data.fotoBase64().trim().isEmpty()) {
            user.setFotoBase64(data.fotoBase64());
        }

        return userRepository.save(user);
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
            throw new IllegalArgumentException("O código de indicação '" + codigo + "' já está em uso. Por favor, escolha outro.");
        }
    }
    
    // --- NOVO: Atualizar localização em tempo real ---
    public void updateLocation(User user, Double lat, Double lng) {
        user.setLastLatitude(lat);
        user.setLastLongitude(lng);
        user.setLastLocationTime(LocalDateTime.now());
        userRepository.save(user);
    }
    // ------------------------------------------------

    private String generateCode(String nome) {
        String prefix = nome.length() >= 3 ? nome.substring(0, 3).toUpperCase() : "USER";
        return prefix + (int)(Math.random() * 1000);
    }
}