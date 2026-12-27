package com.barbersync.barbersync_api.dto.agendamento;

import com.barbersync.barbersync_api.dto.servico.DadosRetornoServico;
import com.barbersync.barbersync_api.dto.usuario.DadosRetornoBarbeiro;
import com.barbersync.barbersync_api.dto.usuario.DadosRetornoCliente;
import com.barbersync.barbersync_api.model.Agendamento;
import com.barbersync.barbersync_api.model.enums.Roles;

import java.time.LocalDateTime;
import java.util.UUID;

public record DadosRetornoAgendamento(
        LocalDateTime dataHoraInicio,
        LocalDateTime dataHoraFinal,
        UUID barbeariaId,
        DadosRetornoCliente clienteAssociado,
        DadosRetornoBarbeiro barbeiroAssociado,
        DadosRetornoServico servicoAssociado
) {
    public DadosRetornoAgendamento(Agendamento agendamento) {
        this(
                agendamento.getDataHoraInicio(),
                agendamento.getDataHoraFinal(),
                agendamento.getBarbearia() != null ? agendamento.getBarbearia().getId() : null,
                new DadosRetornoCliente(
                        agendamento.getCliente().getUsuario().getNome(),
                        agendamento.getCliente().getUsuario().getEmail(),
                        agendamento.getCliente().getTelefone(),
                        Roles.CLIENTE
                ),
                new DadosRetornoBarbeiro(
                        agendamento.getBarbeiro().getUsuario().getNome(),
                        agendamento.getBarbeiro().getUsuario().getEmail(),
                        agendamento.getBarbeiro().getTelefone(),
                        agendamento.getBarbeiro().getCpf(),
                        Roles.BARBEIRO
                ),
                new DadosRetornoServico(agendamento.getServico())
        );
    }
}
