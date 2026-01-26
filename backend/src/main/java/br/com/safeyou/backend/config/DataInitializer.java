package br.com.safeyou.backend.config;

import br.com.safeyou.backend.enums.UserRole;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Configuration
public class DataInitializer {

    @Value("${safeyou.admin.email}")
    private String adminEmail;

    @Value("${safeyou.admin.password}")
    private String adminPassword;

    @Value("${safeyou.admin.nome}")
    private String adminNome;

    @Value("${safeyou.admin.cpf}")
    private String adminCpf;

    @Value("${safeyou.admin.whatsapp}")
    private String adminTelefone;

    @Bean
    @Transactional
    CommandLineRunner initDatabase(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByEmail(adminEmail).isEmpty()) {
                System.out.println(">>> [SECURITY] CRIANDO ADMIN INICIAL...");

                User admin = new User();
                admin.setNome(adminNome);
                admin.setEmail(adminEmail);
                admin.setCpf(adminCpf);
                admin.setTelefone(adminTelefone);
                admin.setPassword(passwordEncoder.encode(adminPassword)); 
                
                admin.setTwoFactorEnabled(false); // Método agora existe em User.java
                admin.setCreatedAt(LocalDateTime.now());
                
                // Novos campos
                admin.setPlanType("ANUAL");
                admin.setStatus("ACTIVE");

                Set<UserRole> roles = new HashSet<>();
                roles.add(UserRole.ADMIN);
                roles.add(UserRole.USER);
                admin.setRoles(roles);

                userRepository.save(admin);
                System.out.println(">>> [SECURITY] ADMIN CRIADO: " + adminEmail);
            }
        };
    }
}