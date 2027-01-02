package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.repository.AgendamentoRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class ValidadorHorarioCliente implements ValidadorAgendamento {

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    @Autowired
    private ServicoRepository servicoRepository;

    @Override
    public void validarAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados) {
        var servico = servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(dados.servicoId(), barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Serviço não encontrado ou inativo para esta barbearia."));

        LocalDateTime dataFinal = dados.dataHoraInicio().plusMinutes(servico.getDuracaoEmMinutos());

        var validador = agendamentoRepository.findByAgendamentoClienteConflict(dados.clienteId(), dados.dataHoraInicio(), dataFinal);

        if (validador) {
            throw new ValidacaoException("Conflito de horários identificado: Cliente já possui agendamentos no mesmo horário. Agende em outro momento!");
        }
    }
}
