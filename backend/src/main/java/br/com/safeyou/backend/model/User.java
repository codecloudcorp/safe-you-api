package br.com.safeyou.backend.model;

import br.com.safeyou.backend.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Table(name = "users")
@Entity(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    
    private String nome;
    
    @Column(unique = true)
    private String email;
    
    @Column(unique = true)
    private String cpf;
    
    private String telefone;
    private String password;

    // Um usuário pode ter múltiplos papéis (Ex: ser USER e EMBAIXADOR ao mesmo tempo)
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    private Set<UserRole> roles = new HashSet<>();

    // Configurações de 2FA
    private boolean isTwoFactorEnabled = false;
    private String twoFactorSecret;

    // Relacionamentos com perfis específicos
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private EmbaixadorProfile embaixadorProfile;

    // Aqui poderia ter um ClientProfile se precisar guardar histórico de buscas
    
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toList());
    }

    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}