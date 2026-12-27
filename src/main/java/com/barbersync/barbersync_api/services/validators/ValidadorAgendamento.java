package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;

public interface ValidadorAgendamento {
    void validarAgendamento(DadosCadastroAgendamento dados);
}
