package br.com.safeyou.backend.controller;

import br.com.safeyou.backend.dto.ContactDTO;
import br.com.safeyou.backend.service.ContactService;
import br.com.safeyou.backend.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/contacts")
public class ContactController {

    @Autowired
    private ContactService contactService;

    @Autowired
    private TokenService tokenService;

    @GetMapping
    public ResponseEntity<List<ContactDTO>> getContacts(@RequestHeader("Authorization") String token) {
        String email = tokenService.validateToken(token.replace("Bearer ", ""));
        List<ContactDTO> contacts = contactService.listContacts(email);
        return ResponseEntity.ok(contacts);
    }

    @PostMapping
    public ResponseEntity<?> saveContact(@RequestHeader("Authorization") String token, @RequestBody ContactDTO dto) {
        String email = tokenService.validateToken(token.replace("Bearer ", ""));
        contactService.saveContact(email, dto);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/location")
    public ResponseEntity<?> startLocation(@PathVariable Long id, @RequestBody ContactDTO dto) {
        contactService.startLocationSharing(id, dto.getLocationDuration());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/location")
    public ResponseEntity<?> stopLocation(@PathVariable Long id) {
        contactService.stopLocationSharing(id);
        return ResponseEntity.ok().build();
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteContact(@PathVariable Long id) {
        contactService.deleteContact(id);
        return ResponseEntity.ok().build();
    }
}