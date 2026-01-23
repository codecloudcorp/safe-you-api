package br.com.safeyou.backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "contacts")
public class Contact {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String name;
    private String relation;
    private String phone;
    private String email;
    
    @Column(name = "is_emergency")
    private Boolean isEmergency;

    @Column(name = "location_active")
    private Boolean locationActive;

    @Column(name = "location_end_time")
    private LocalDateTime locationEndTime;
}