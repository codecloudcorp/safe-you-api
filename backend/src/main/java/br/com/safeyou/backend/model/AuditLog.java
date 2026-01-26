package br.com.safeyou.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String adminName;
    private String action;
    private String target;
    private String details;
    private LocalDateTime createdAt = LocalDateTime.now();
}