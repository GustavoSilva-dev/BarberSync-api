package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.embeddable.Contato;
import jakarta.validation.constraints.Email;

public record DadosContato(
        String telefone,

        @Email(message = "O e-mail informado deve ser válido, exemplo: contato@dominio.com.")
        String emailContato
) {
    public DadosContato(Contato contato) {
        this(
                contato != null ? contato.getTelefone() : null,
                contato != null ? contato.getEmailContato() : null
        );
    }

    public Contato toEntity() {
        return new Contato(telefone, emailContato);
    }
}
