package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;

import java.util.UUID;

public interface ValidadorAgendamento {
    void validarAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados);
}
