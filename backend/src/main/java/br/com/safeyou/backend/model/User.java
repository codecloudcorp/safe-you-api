package br.com.safeyou.backend.model;

import br.com.safeyou.backend.enums.UserRole;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
@EqualsAndHashCode(of = "id")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String nome;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    private String cpf;
    private String telefone;
    
    @JsonIgnore
    private String password;

    @Column(name = "foto_base64", columnDefinition = "TEXT")
    private String fotoBase64;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate nascimento;

    @Column(name = "is_two_factor_enabled")
    private Boolean isTwoFactorEnabled = false;
    
    @JsonIgnore
    @Column(name = "two_factor_secret")
    private String twoFactorSecret;

    // --- NOVOS CAMPOS ---
    @Column(name = "plan_type")
    private String planType = "AVULSO";

    private Integer credits = 0;

    @Column(name = "plan_expires_at")
    private LocalDateTime planExpiresAt;

    private String status = "ACTIVE";

    @Column(name = "referral_code")
    private String referralCode;

    // Rastreamento
    @Column(name = "last_latitude")
    private Double lastLatitude;
    @Column(name = "last_longitude")
    private Double lastLongitude;
    @Column(name = "last_location_time")
    private LocalDateTime lastLocationTime;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "roles")
    @Enumerated(EnumType.STRING)
    private Set<UserRole> roles = new HashSet<>();

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private EmbaixadorProfile embaixadorProfile;

    // --- Security Methods ---

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .collect(Collectors.toList());
    }

    @Override
    public String getUsername() { return email; }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() { return !"BANNED".equalsIgnoreCase(status); }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return true; }
    
    // Auxiliar para evitar NPE com Boolean Wrapper
    public boolean isTwoFactorEnabled() {
        return Boolean.TRUE.equals(this.isTwoFactorEnabled);
    }
    
    // Setter explícito para resolver ambiguidade do Lombok/Java com 'is'
    public void setTwoFactorEnabled(boolean enabled) {
        this.isTwoFactorEnabled = enabled;
    }
}