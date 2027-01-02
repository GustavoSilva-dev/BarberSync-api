package com.barbersync.barbersync_api.dto.agendamento;

import com.barbersync.barbersync_api.dto.servico.DadosRetornoServico;
import com.barbersync.barbersync_api.dto.usuario.DadosUsuarioResumo;
import com.barbersync.barbersync_api.model.Agendamento;

import java.time.LocalDateTime;
import java.util.UUID;

public record DadosRetornoAgendamento(
        LocalDateTime dataHoraInicio,
        LocalDateTime dataHoraFinal,
        UUID barbeariaId,
        DadosUsuarioResumo clienteAssociado,
        DadosUsuarioResumo barbeiroAssociado,
        DadosRetornoServico servicoAssociado
) {
    public DadosRetornoAgendamento(Agendamento agendamento) {
        this(
                agendamento.getDataHoraInicio(),
                agendamento.getDataHoraFinal(),
                agendamento.getBarbearia() != null ? agendamento.getBarbearia().getId() : null,
                new DadosUsuarioResumo(agendamento.getCliente()),
                new DadosUsuarioResumo(agendamento.getBarbeiro()),
                new DadosRetornoServico(agendamento.getServico())
        );
    }
}
