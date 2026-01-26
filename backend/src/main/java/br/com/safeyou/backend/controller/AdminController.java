package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.AdminDashboardDTOs.*;
import br.com.safeyou.backend.model.Coupon;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/metrics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DashboardMetricsDTO> getMetrics() {
        return ResponseEntity.ok(adminService.getDashboardMetrics());
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserListDTO>> listUsers() {
        return ResponseEntity.ok(adminService.listAllUsers());
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createUser(@RequestBody CreateUpdateUserDTO data, @AuthenticationPrincipal User admin) {
        adminService.createUser(data);
        adminService.logAction(admin.getNome(), "CREATE", data.name(), "Criou usuário: " + data.email());
        return ResponseEntity.ok().body("Usuário criado com sucesso");
    }

    // --- NOVO: Endpoint para Editar Usuário ---
    @PutMapping("/users/{id}") 
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateUser(@PathVariable String id, @RequestBody CreateUpdateUserDTO data, @AuthenticationPrincipal User admin) {
        adminService.updateUser(id, data);
        adminService.logAction(admin.getNome(), "UPDATE", data.name(), "Atualizou usuário: " + data.email());
        return ResponseEntity.ok().body("Usuário atualizado com sucesso");
    }
    
    // --- NOVO: Endpoint para Deletar Usuário ---
    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable String id, @AuthenticationPrincipal User admin) {
        adminService.deleteUser(id);
        adminService.logAction(admin.getNome(), "DELETE", "ID " + id, "Removeu usuário");
        return ResponseEntity.ok().build();
    }

    @GetMapping("/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CouponDTO>> listCoupons() {
        return ResponseEntity.ok(adminService.listCoupons());
    }

    @PostMapping("/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> createCoupon(@RequestBody Coupon coupon, @AuthenticationPrincipal User admin) {
        adminService.createCoupon(coupon);
        adminService.logAction(admin.getNome(), "CREATE", "Cupom " + coupon.getCode(), "Criou cupom");
        return ResponseEntity.ok().build();
    }
    
    @DeleteMapping("/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCoupon(@PathVariable Long id, @AuthenticationPrincipal User admin) {
        adminService.deleteCoupon(id);
        adminService.logAction(admin.getNome(), "DELETE", "Cupom ID " + id, "Removeu cupom");
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditLogDTO>> listAuditLogs() {
        return ResponseEntity.ok(adminService.getAuditLogs());
    }
}