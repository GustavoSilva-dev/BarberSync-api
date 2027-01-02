package com.barbersync.barbersync_api.services.validators;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class ValidadorBarbeiroAtivo implements ValidadorAgendamento {

    private static final List<Roles> ROLES_ATENDIMENTO = List.of(Roles.BARBEIRO, Roles.ADMIN);

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Autowired
    private ServicoRepository servicoRepository;

    @Override
    public void validarAgendamento(DadosCadastroAgendamento dados) throws EntityNotFoundException {
        if (dados.barbeiroId() == null) {
            throw new EntityNotFoundException("Passe o ID do barbeiro correspondente");
        }

        if (!usuariosRepository.existsById(dados.barbeiroId())) {
            throw new EntityNotFoundException("Barbeiro não encontrado no sistema.");
        }

        UUID barbeariaId = resolverBarbeariaId(dados);
        if (barbeariaId == null) {
            throw new ValidacaoException("Não foi possível identificar a barbearia para validar o barbeiro.");
        }

        boolean vinculoValido = barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(
                barbeariaId,
                dados.barbeiroId(),
                ROLES_ATENDIMENTO
        );
        if (!vinculoValido) {
            throw new ValidacaoException("O usuário selecionado não possui vínculo ativo como barbeiro ou admin nesta barbearia.");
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
