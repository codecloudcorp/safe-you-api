package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.LoginDTO;
import br.com.safeyou.backend.dto.RegisterDTO;
import br.com.safeyou.backend.dto.TokenDTO;
import br.com.safeyou.backend.enums.UserRole;
import br.com.safeyou.backend.model.EmbaixadorProfile;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.util.Utils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final CodeVerifier codeVerifier;
    private final SecretGenerator secretGenerator;
    private final QrGenerator qrGenerator;

    @Transactional
    public TokenDTO register(RegisterDTO data) {
        if (!data.password().equals(data.confirmPassword())) {
            throw new IllegalArgumentException("As senhas não coincidem.");
        }
        if (!data.termosAceitos()) {
            throw new IllegalArgumentException("Os termos de uso são obrigatórios.");
        }

        User user = userRepository.findByLoginIdentifier(data.email())
                .or(() -> userRepository.findByLoginIdentifier(data.cpf()))
                .orElse(null);

        if (user == null) {
            user = new User();
            user.setNome(data.nome());
            user.setEmail(data.email());
            user.setCpf(data.cpf());
            user.setTelefone(data.telefone());
            user.setPassword(passwordEncoder.encode(data.password()));
        }

        aplicarRoles(user, data.tipoConta());
        userRepository.save(user);

        String token = tokenService.generateToken(user);
        return new TokenDTO(token, user.getRoles().stream().map(Enum::name).toList(), false);
    }

    public TokenDTO login(LoginDTO data) {
        User user = userRepository.findByLoginIdentifier(data.login())
                .orElseThrow(() -> new BadCredentialsException("Credenciais inválidas"));

        if (!passwordEncoder.matches(data.password(), user.getPassword())) {
            throw new BadCredentialsException("Credenciais inválidas");
        }

        // Validação de 2FA
        if (user.isTwoFactorEnabled()) {
            if (data.code2FA() == null || data.code2FA().isEmpty()) {
                // Retorna que o 2FA é exigido (is2faRequired = true)
                return new TokenDTO(null, null, true);
            }
            if (!codeVerifier.isValidCode(user.getTwoFactorSecret(), data.code2FA())) {
                throw new BadCredentialsException("Código 2FA inválido");
            }
        }

        String token = tokenService.generateToken(user);
        return new TokenDTO(token, user.getRoles().stream().map(Enum::name).toList(), false);
    }

    // --- MÉTODOS PARA ATIVAÇÃO DO 2FA ---

    public String generate2FASecret(User user) {
        String secret = secretGenerator.generate();
        user.setTwoFactorSecret(secret);
        userRepository.save(user);
        return secret;
    }

    public String getQrCode(User user) throws Exception {
        QrData data = new QrData.Builder()
                .label(user.getEmail())
                .secret(user.getTwoFactorSecret())
                .issuer("SafeYou")
                .build();
        return Utils.getDataUriForImage(qrGenerator.generate(data), qrGenerator.getImageMimeType());
    }

    public void verifyAndActivate2FA(User user, String code) {
        if (codeVerifier.isValidCode(user.getTwoFactorSecret(), code)) {
            user.setTwoFactorEnabled(true);
            userRepository.save(user);
        } else {
            throw new BadCredentialsException("Código de ativação inválido");
        }
    }

    private void aplicarRoles(User user, RegisterDTO.TipoContaIntencao tipo) {
        user.getRoles().add(UserRole.USER);
        if (tipo == RegisterDTO.TipoContaIntencao.EMBAIXADORA || tipo == RegisterDTO.TipoContaIntencao.AMBAS) {
            user.getRoles().add(UserRole.EMBAIXADOR);
            if (user.getEmbaixadorProfile() == null) {
                EmbaixadorProfile profile = new EmbaixadorProfile();
                profile.setUser(user);
                profile.setCodigoAfiliado(gerarCodigoAfiliado(user.getNome()));
                user.setEmbaixadorProfile(profile);
            }
        }
    }

    private String gerarCodigoAfiliado(String nome) {
        String prefix = nome.split(" ")[0].toUpperCase();
        if(prefix.length() < 3) prefix = "USER";
        return prefix + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}