package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ValidadorClienteAtivo implements ValidadorAgendamento {

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Override
    public void validarAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados) throws EntityNotFoundException {
        if (dados.clienteId() == null) {
            throw new EntityNotFoundException("Passe o ID do cliente correspondente");
        }

        if (!usuariosRepository.existsById(dados.clienteId())) {
            throw new EntityNotFoundException("Cliente não encontrado no sistema.");
        }

        barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbeariaId, dados.clienteId())
                .ifPresent(vinculo -> {
                    if (!Boolean.TRUE.equals(vinculo.getAtivo())) {
                        throw new ValidacaoException("Cliente está inativo nesta barbearia.");
                    }
                });
    }
}
