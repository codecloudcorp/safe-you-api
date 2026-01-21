package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.LoginDTO;
import br.com.safeyou.backend.dto.RegisterDTO;
import br.com.safeyou.backend.dto.TokenDTO;
import br.com.safeyou.backend.enums.UserRole;
import br.com.safeyou.backend.model.EmbaixadorProfile;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import dev.samstevens.totp.code.CodeVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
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
    private final AuthenticationManager authenticationManager;
    private final CodeVerifier codeVerifier;

    @Transactional
    public TokenDTO register(RegisterDTO data) {
        // 1. Validações Básicas
        if (!data.password().equals(data.confirmPassword())) {
            throw new IllegalArgumentException("As senhas não coincidem.");
        }
        if (!data.termosAceitos()) {
            throw new IllegalArgumentException("Os termos de uso são obrigatórios.");
        }

        // 2. Verifica existência (lógica de unificação mantida)
        // Tenta achar por qualquer um dos dados para evitar duplicidade
        User user = userRepository.findByLoginIdentifier(data.email())
                .or(() -> userRepository.findByLoginIdentifier(data.cpf()))
                .orElse(null);

        // 3. Criação ou Atualização
        if (user == null) {
            user = new User();
            user.setNome(data.nome());
            user.setEmail(data.email());
            user.setCpf(data.cpf());
            user.setTelefone(data.telefone());
            user.setPassword(passwordEncoder.encode(data.password()));
        }

        // 4. Atribuição de Roles baseada na escolha (USUARIO, EMBAIXADORA, AMBAS)
        aplicarRoles(user, data.tipoConta());

        userRepository.save(user);

        // Gera token para login automático
        String token = tokenService.generateToken(user);
        return new TokenDTO(token, user.getRoles().stream().map(Enum::name).toList(), false);
    }

    public TokenDTO login(LoginDTO data) {
        // 1. Busca flexível (CPF, Email ou Telefone)
        User user = userRepository.findByLoginIdentifier(data.login())
                .orElseThrow(() -> new BadCredentialsException("Usuário não encontrado / Credenciais inválidas"));

        // 2. Verificação 2FA (se ativado)
        if (user.isTwoFactorEnabled()) {
            if (data.code2FA() == null || data.code2FA().isEmpty()) {
                return new TokenDTO(null, null, true);
            }
            if (!codeVerifier.isValidCode(user.getTwoFactorSecret(), data.code2FA())) {
                throw new BadCredentialsException("Código 2FA inválido");
            }
        }

        // 3. Validação de Senha (Manual aqui pois o AuthenticationManager padrão busca só por username)
        if (!passwordEncoder.matches(data.password(), user.getPassword())) {
            throw new BadCredentialsException("Senha incorreta");
        }

        // Se chegou aqui, sucesso
        String token = tokenService.generateToken(user);
        return new TokenDTO(token, user.getRoles().stream().map(Enum::name).toList(), false);
    }

    private void aplicarRoles(User user, RegisterDTO.TipoContaIntencao tipo) {
        // Todo mundo é USER na base para poder logar e ver perfil básico
        user.getRoles().add(UserRole.USER);

        boolean viraEmbaixadora = (tipo == RegisterDTO.TipoContaIntencao.EMBAIXADORA || tipo == RegisterDTO.TipoContaIntencao.AMBAS);

        if (viraEmbaixadora) {
            user.getRoles().add(UserRole.EMBAIXADOR);
            
            // Cria perfil se não existir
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
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return prefix + suffix;
    }
}