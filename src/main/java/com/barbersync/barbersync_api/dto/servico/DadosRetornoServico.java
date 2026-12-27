package com.barbersync.barbersync_api.dto.servico;

import com.barbersync.barbersync_api.model.Servico;

import java.math.BigDecimal;
import java.util.UUID;

public record DadosRetornoServico(
        Long id,
        String nome,
        String descricao,
        BigDecimal preco,
        Integer duracaoEmMinutos,
        Boolean ativo,
        UUID barbeariaId
) {
    public DadosRetornoServico(Servico servico) {
        this(
                servico.getId(),
                servico.getNome(),
                servico.getDescricao(),
                servico.getPreco(),
                servico.getDuracaoEmMinutos(),
                servico.getAtivo(),
                servico.getBarbearia() != null ? servico.getBarbearia().getId() : null
        );
    }
}
