package com.barbersync.barbersync_api.dto.auth;

import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.enums.Roles;

import java.util.UUID;

public record DadosVinculoResumo(
        UUID barbeariaId,
        String barbeariaNome,
        Roles role
) {
    public DadosVinculoResumo(BarbeariaUsuario vinculo) {
        this(
                vinculo.getBarbearia().getId(),
                vinculo.getBarbearia().getNome(),
                vinculo.getRole()
        );
    }
}
