package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.enums.Roles;

import java.time.LocalDateTime;
import java.util.UUID;

public record DadosRetornoBarbeariaUsuario(
        UUID id,
        UUID barbeariaId,
        Long usuarioId,
        String usuarioNome,
        String usuarioEmail,
        Roles role,
        Boolean ativo,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public DadosRetornoBarbeariaUsuario(BarbeariaUsuario vinculo) {
        this(
                vinculo.getId(),
                vinculo.getBarbearia().getId(),
                vinculo.getUsuario().getId(),
                vinculo.getUsuario().getNome(),
                vinculo.getUsuario().getEmail(),
                vinculo.getRole(),
                vinculo.getAtivo(),
                vinculo.getCreatedAt(),
                vinculo.getUpdatedAt()
        );
    }
}
