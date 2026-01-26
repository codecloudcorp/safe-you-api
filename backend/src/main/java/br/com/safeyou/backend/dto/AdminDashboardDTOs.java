package br.com.safeyou.backend.dto;

import java.time.LocalDate;
import java.util.List;

public class AdminDashboardDTOs {

    public record DashboardMetricsDTO(
        long onlineUsers,
        double monthlyRevenue,
        String latency
    ) {}

    public record UserProfileDTO(
        String id, 
        String name, 
        String email, 
        String cpf, 
        String whatsapp, 
        List<String> roles,
        boolean is2FAEnabled
    ) {}

    public record UserListDTO(
        String id,
        String name,
        String email,
        String cpf,
        String whatsapp,
        List<String> roles,
        String plan, // "Active", "Expired"
        String expires,
        String planType, // "AVULSO", "ANUAL"
        String pix,
        String referralCode
    ) {}
    
    // DTO for creating/updating users from the dashboard
    public record CreateUpdateUserDTO(
        String name,
        String email,
        String cpf,
        String whatsapp,
        String password,
        String confirmPassword,
        List<String> roles,
        String pix,
        String referralCode,
        String planType,
        Integer creditsToAdd,
        Integer durationValue,
        String durationUnit
    ) {}

    public record CouponDTO(
        Long id,
        String code,
        Integer discount,
        LocalDate validUntil,
        Integer maxUses,
        Integer usedCount,
        String status
    ) {}
    
    public record AuditLogDTO(
        Long id,
        String admin,
        String action,
        String target,
        String details,
        String time
    ) {}
}