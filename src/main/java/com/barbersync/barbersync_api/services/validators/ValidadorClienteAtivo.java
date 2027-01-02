package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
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

    @Autowired
    private ServicoRepository servicoRepository;

    @Override
    public void validarAgendamento(DadosCadastroAgendamento dados) throws EntityNotFoundException {
        if (dados.clienteId() == null) {
            throw new EntityNotFoundException("Passe o ID do cliente correspondente");
        }

        if (!usuariosRepository.existsById(dados.clienteId())) {
            throw new EntityNotFoundException("Cliente não encontrado no sistema.");
        }

        UUID barbeariaId = resolverBarbeariaId(dados);
        if (barbeariaId != null) {
            barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbeariaId, dados.clienteId())
                    .ifPresent(vinculo -> {
                        if (!Boolean.TRUE.equals(vinculo.getAtivo())) {
                            throw new ValidacaoException("Cliente está inativo nesta barbearia.");
                        }
                    });
        }
    }

    private UUID resolverBarbeariaId(DadosCadastroAgendamento dados) {
        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        if (barbeariaId != null) {
            return barbeariaId;
        }
        if (dados.servicoId() == null) {
            return null;
        }
        return servicoRepository.findById(dados.servicoId())
                .map(Servico::getBarbearia)
                .map(Barbearia::getId)
                .orElse(null);
    }
}
