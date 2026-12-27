package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.Barbearia;

import java.time.LocalDateTime;
import java.util.UUID;

public record DadosRetornoBarbearia(
        UUID id,
        String nome,
        String cnpj,
        String logoUrl,
        DadosContato contato,
        DadosEndereco endereco,
        String timezone,
        Integer tempoAntecedenciaCancelamento,
        Integer intervaloSlotMin,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public DadosRetornoBarbearia(Barbearia barbearia) {
        this(
                barbearia.getId(),
                barbearia.getNome(),
                barbearia.getCnpj(),
                barbearia.getLogoUrl(),
                barbearia.getContato() != null ? new DadosContato(barbearia.getContato()) : null,
                barbearia.getEndereco() != null ? new DadosEndereco(barbearia.getEndereco()) : null,
                barbearia.getTimezone(),
                barbearia.getTempoAntecedenciaCancelamento(),
                barbearia.getIntervaloSlotMin(),
                barbearia.getCreatedAt(),
                barbearia.getUpdatedAt()
        );
    }
}
