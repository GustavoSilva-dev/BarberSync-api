package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ValidadorServicoAtivo implements ValidadorAgendamento {

    @Autowired
    private ServicoRepository servicoRepository;

    @Override
    public void validarAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados) throws EntityNotFoundException {
        if (dados.servicoId() == null) {
            throw new EntityNotFoundException("Passe o ID do serviço correspondente");
        }

        var servicoAtivo = servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(dados.servicoId(), barbeariaId);
        if (servicoAtivo.isEmpty()) {
            throw new EntityNotFoundException("Serviço não encontrado ou inativo para esta barbearia.");
        }
    }
}
