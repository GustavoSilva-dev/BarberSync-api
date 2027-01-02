package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class ValidadorAntecedencia implements ValidadorAgendamento {

    @Override
    public void validarAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados) {
        boolean antecedenciaValida = dados.dataHoraInicio().isAfter(LocalDateTime.now().plusMinutes(30));

        if (!antecedenciaValida) {
            throw new ValidacaoException("HORÁRIO INVÁLIDO: O agendamento precisa ser feito pelo menos com 30 minutos de antecedência.");
        }
    }
}
