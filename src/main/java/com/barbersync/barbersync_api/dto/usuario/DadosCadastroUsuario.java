package com.barbersync.barbersync_api.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record DadosCadastroUsuario(
        @NotBlank(message = "O campo nome é obrigatório.")
        String nome,

        @NotBlank(message = "O campo email é obrigatório.")
        @Email(message = "O e-mail informado deve ser válido, exemplo: usuario@dominio.com.")
        String email,

        @NotBlank(message = "O campo senha é obrigatório.")
        String senha,

        String telefone,

        String cpf
) {
}
