package br.com.safeyou.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "coupons")
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String code;
    
    private Integer discount;
    private LocalDate validUntil;
    private Integer maxUses;
    private Integer usedCount = 0;
    private String status = "ACTIVE";
}