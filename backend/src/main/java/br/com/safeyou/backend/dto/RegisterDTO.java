package br.com.safeyou.backend.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.br.CPF;

public record RegisterDTO(
    @NotBlank(message = "O nome é obrigatório")
    String nome,

    @NotBlank(message = "O CPF é obrigatório")
    @CPF(message = "CPF inválido")
    String cpf,

    @NotBlank(message = "O email é obrigatório")
    @Email(message = "Formato de email inválido")
    String email,

    @NotBlank(message = "O telefone é obrigatório")
    String telefone,

    @NotBlank(message = "A senha é obrigatória")
    String password,

    @NotBlank(message = "A confirmação de senha é obrigatória")
    String confirmPassword,

    @NotNull(message = "Selecione o tipo de conta")
    TipoContaIntencao tipoConta, // Enum definido abaixo ou em arquivo separado

    @AssertTrue(message = "Você deve aceitar os termos de uso e privacidade")
    boolean termosAceitos
) {
    public enum TipoContaIntencao {
        USUARIO,
        EMBAIXADORA,
        AMBAS
    }
}