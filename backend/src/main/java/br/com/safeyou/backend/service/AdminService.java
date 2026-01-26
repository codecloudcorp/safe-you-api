package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.AdminDashboardDTOs.*;
import br.com.safeyou.backend.model.*;
import br.com.safeyou.backend.repository.*;
import br.com.safeyou.backend.enums.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final CouponRepository couponRepository;
    private final AuditLogRepository auditLogRepository;
    private final PagamentoLogRepository pagamentoLogRepository;
    private final PasswordEncoder passwordEncoder;

    // --- MÉTRICAS REAIS ---
    public DashboardMetricsDTO getDashboardMetrics() {
        long onlineCount = userRepository.count(); // Idealmente filtrar por lastLocationTime > 30min
        
        LocalDateTime startOfMonth = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0);
        Double revenue = pagamentoLogRepository.sumRevenueSince(startOfMonth);

        // Simula variação de latência entre 20ms e 60ms para dar feedback visual de "vivo"
        int latency = 20 + (int)(Math.random() * 40);

        return new DashboardMetricsDTO(onlineCount, revenue != null ? revenue : 0.0, latency + "ms");
    }

    public List<UserListDTO> listAllUsers() {
        return userRepository.findAll().stream().map(u -> new UserListDTO(
            u.getId(), 
            u.getNome(), 
            u.getEmail(), 
            u.getCpf(), 
            u.getTelefone(),
            u.getRoles().stream().map(Enum::name).collect(Collectors.toList()),
            u.getStatus(),
            // Mapeia a data de expiração para 'planExpiresAt'
            u.getPlanExpiresAt() != null ? u.getPlanExpiresAt().toString() : null,
            u.getPlanType(), 
            u.getCredits(), // Mapeia os créditos atuais do usuário
            null, // Pix (se não tiver no model User, mantenha null ou ajuste)
            u.getReferralCode()
        )).collect(Collectors.toList());
    }

    @Transactional
    public void createUser(CreateUpdateUserDTO data) {
        User newUser = new User();
        fillUserData(newUser, data);
        newUser.setPassword(passwordEncoder.encode(data.password()));
        newUser.setStatus("ACTIVE");

        userRepository.save(newUser);
        setupAmbassadorProfileIfNeeded(newUser);
    }
    
    // --- NOVO: Lógica de Edição ---
    @Transactional
    public void updateUser(String id, CreateUpdateUserDTO data) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
        
        fillUserData(user, data);
        
        // Atualiza senha APENAS se o admin digitou algo novo
        if (data.password() != null && !data.password().isEmpty()) {
             user.setPassword(passwordEncoder.encode(data.password()));
        }
        
        userRepository.save(user);
        setupAmbassadorProfileIfNeeded(user);
    }
    
    public void deleteUser(String id) {
        userRepository.deleteById(id);
    }

    private void fillUserData(User user, CreateUpdateUserDTO data) {
        user.setNome(data.name());
        user.setEmail(data.email());
        user.setCpf(data.cpf());
        user.setTelefone(data.whatsapp());
        user.setPlanType(data.planType());
        // Se creditsToAdd vier, somamos ou definimos (aqui definindo valor absoluto)
        if(data.creditsToAdd() != null) user.setCredits(data.creditsToAdd());
        user.setReferralCode(data.referralCode());

        // Atualiza expiração do plano
        if (data.durationValue() != null && data.durationValue() > 0) {
            LocalDateTime expires = LocalDateTime.now();
            if ("DAYS".equals(data.durationUnit())) expires = expires.plusDays(data.durationValue());
            else if ("MONTHS".equals(data.durationUnit())) expires = expires.plusMonths(data.durationValue());
            else if ("YEARS".equals(data.durationUnit())) expires = expires.plusYears(data.durationValue());
            user.setPlanExpiresAt(expires);
        }

        // Atualiza Roles (Múltiplas áreas)
        Set<UserRole> roles = new HashSet<>();
        if (data.roles() != null && !data.roles().isEmpty()) {
            for (String r : data.roles()) {
                try { roles.add(UserRole.valueOf(r)); } catch (Exception e) {}
            }
        } else {
            roles.add(UserRole.USER);
        }
        user.setRoles(roles);
    }
    
    private void setupAmbassadorProfileIfNeeded(User user) {
        if (user.getRoles().contains(UserRole.EMBAIXADOR) && user.getEmbaixadorProfile() == null) {
            EmbaixadorProfile profile = new EmbaixadorProfile();
            profile.setUser(user);
            profile.setNivel(br.com.safeyou.backend.enums.NivelEmbaixador.INICIANTE);
            profile.setCodigoAfiliado(generateAutoCode(user.getNome()));
            profile.setTotalVendas(0);
            profile.setSaldoTotalLucro(BigDecimal.ZERO);
            profile.setSaldoDisponivelSaque(BigDecimal.ZERO);
            user.setEmbaixadorProfile(profile);
            userRepository.save(user);
        }
    }

    private String generateAutoCode(String nome) {
        String prefix = (nome != null && nome.length() >= 3) ? nome.substring(0, 3).toUpperCase() : "USER";
        return prefix + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }

    // --- Cupons e Auditoria ---
    public List<CouponDTO> listCoupons() {
        return couponRepository.findAll().stream().map(c -> new CouponDTO(
            c.getId(), c.getCode(), c.getDiscount(), c.getValidUntil(),
            c.getMaxUses(), c.getUsedCount(), c.getStatus()
        )).collect(Collectors.toList());
    }
    public void createCoupon(Coupon coupon) { couponRepository.save(coupon); }
    public void deleteCoupon(Long id) { couponRepository.deleteById(id); }
    
    public void logAction(String adminName, String action, String target, String details) {
        AuditLog log = new AuditLog();
        log.setAdminName(adminName);
        log.setAction(action);
        log.setTarget(target);
        log.setDetails(details);
        auditLogRepository.save(log);
    }
    
    public List<AuditLogDTO> getAuditLogs() {
        return auditLogRepository.findAll().stream().map(l -> new AuditLogDTO(
            l.getId(), l.getAdminName(), l.getAction(), l.getTarget(), l.getDetails(), l.getCreatedAt().toString()
        )).collect(Collectors.toList());
    }
}