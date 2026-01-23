package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.ContactDTO;
import br.com.safeyou.backend.model.Contact;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.ContactRepository;
import br.com.safeyou.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ContactService {

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private UserRepository userRepository;

    public List<ContactDTO> listContacts(String userEmail) {
        // Agora funciona porque findByEmail retorna Optional
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        return contactRepository.findByUserId(user.getId()).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public void saveContact(String userEmail, ContactDTO dto) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Contact contact = new Contact();
        
        // CORREÇÃO NULL SAFETY: Verifica se o ID existe e é maior que 0
        if (dto.getId() != null && dto.getId() > 0) {
            contact = contactRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Contato não encontrado"));
            
            if (!contact.getUser().getId().equals(user.getId())) {
                throw new RuntimeException("Acesso negado a este contato");
            }
        } else {
            contact.setUser(user);
        }

        contact.setName(dto.getName());
        contact.setRelation(dto.getRelation());
        contact.setPhone(dto.getPhone());
        contact.setEmail(dto.getEmail());
        contact.setIsEmergency(dto.getIsEmergency());

        if (contact.getLocationActive() == null) {
            contact.setLocationActive(false);
        }

        contactRepository.save(contact);
    }

    public void startLocationSharing(Long contactId, String duration) {
        // CORREÇÃO NULL SAFETY
        if (contactId == null) throw new IllegalArgumentException("ID do contato é obrigatório");

        Contact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new RuntimeException("Contato não encontrado"));

        contact.setLocationActive(true);
        LocalDateTime endTime = null;

        if (duration != null && !"always".equals(duration)) {
            long hours = 1;
            try {
                if (duration.endsWith("h")) {
                    hours = Long.parseLong(duration.replace("h", ""));
                } else if (duration.endsWith("d")) {
                    hours = Long.parseLong(duration.replace("d", "")) * 24;
                } else if (duration.endsWith("w")) {
                    hours = Long.parseLong(duration.replace("w", "")) * 168;
                } else if (duration.endsWith("m")) {
                    hours = Long.parseLong(duration.replace("m", "")) * 720;
                }
            } catch (NumberFormatException e) {
                hours = 1; 
            }
            endTime = LocalDateTime.now().plusHours(hours);
        }

        contact.setLocationEndTime(endTime);
        contactRepository.save(contact);
    }

    public void stopLocationSharing(Long contactId) {
        if (contactId == null) return;

        Contact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new RuntimeException("Contato não encontrado"));

        contact.setLocationActive(false);
        contact.setLocationEndTime(null);
        contactRepository.save(contact);
    }

    public void deleteContact(Long contactId) {
        if (contactId != null) {
            contactRepository.deleteById(contactId);
        }
    }

    private ContactDTO convertToDTO(Contact c) {
        ContactDTO dto = new ContactDTO();
        dto.setId(c.getId());
        dto.setName(c.getName());
        dto.setRelation(c.getRelation());
        dto.setPhone(c.getPhone());
        dto.setEmail(c.getEmail());
        dto.setIsEmergency(c.getIsEmergency());
        
        boolean isActive = Boolean.TRUE.equals(c.getLocationActive());
        
        if (isActive && c.getLocationEndTime() != null && c.getLocationEndTime().isBefore(LocalDateTime.now())) {
            isActive = false;
            c.setLocationActive(false);
            contactRepository.save(c);
        }
        
        dto.setLocationActive(isActive);
        return dto;
    }
}