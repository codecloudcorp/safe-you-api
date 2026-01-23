package br.com.safeyou.backend.dto;

import lombok.Data;

@Data
public class ContactDTO {
    private Long id;
    private String name;
    private String relation;
    private String phone;
    private String email;
    private Boolean isEmergency;
    // Dados de resposta da localização
    private Boolean locationActive;
    private String locationDuration; 
}