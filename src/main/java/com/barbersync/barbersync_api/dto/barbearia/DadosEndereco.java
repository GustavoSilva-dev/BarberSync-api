package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.embeddable.Endereco;

public record DadosEndereco(
        String cep,
        String estado
) {
    public DadosEndereco(Endereco endereco) {
        this(
                endereco != null ? endereco.getCep() : null,
                endereco != null ? endereco.getEstado() : null
        );
    }

    public Endereco toEntity() {
        return new Endereco(cep, estado);
    }
}
