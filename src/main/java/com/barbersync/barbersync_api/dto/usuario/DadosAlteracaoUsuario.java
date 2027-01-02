package com.barbersync.barbersync_api.dto.usuario;

import jakarta.validation.constraints.Email;

public record DadosAlteracaoUsuario(
        String nome,

        @Email(message = "O e-mail informado deve ser válido, exemplo: usuario@dominio.com.")
        String email,

        String senha,

        String telefone,

        String cpf
) {
}
