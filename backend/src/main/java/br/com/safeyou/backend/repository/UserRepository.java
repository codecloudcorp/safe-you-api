package br.com.safeyou.backend.repository;

import br.com.safeyou.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    
    // CORREÇÃO: Retorno alterado de User para Optional<User>
    Optional<User> findByEmail(String email);
    Optional<User> findByCpf(String cpf);

    // Método mágico para o Login Flexível (Email, CPF ou Telefone)
    @Query("SELECT u FROM users u WHERE u.email = :login OR u.cpf = :login OR u.telefone = :login")
    Optional<User> findByLoginIdentifier(@Param("login") String login);
}