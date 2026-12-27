package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.enums.Roles;
import jakarta.validation.constraints.NotNull;

public record DadosVinculoBarbeariaUsuario(
        @NotNull(message = "O campo usuarioId é obrigatório.")
        Long usuarioId,

        @NotNull(message = "O campo role é obrigatório.")
        Roles role
) {
}
