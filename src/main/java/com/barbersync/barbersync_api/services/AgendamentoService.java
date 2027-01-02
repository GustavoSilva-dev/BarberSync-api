package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.dto.email.DadosEmail;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.middlewares.EmailService;
import com.barbersync.barbersync_api.model.Agendamento;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.StatusAgendamento;
import com.barbersync.barbersync_api.repository.AgendamentoRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.validators.ValidadorAgendamento;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class AgendamentoService {

    private static final int ANTECEDENCIA_CANCELAMENTO_PADRAO_MIN = 30;
    private static final List<Roles> ROLES_ATENDIMENTO = List.of(Roles.BARBEIRO, Roles.ADMIN);

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private ServicoRepository servicoRepository;

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    @Autowired
    private BarbeariaRepository barbeariaRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Autowired
    private List<ValidadorAgendamento> validadores;

    @Autowired
    private EmailService emailService;

    public Page<Agendamento> listarAgendamentos(UUID barbeariaId, Pageable pageable) {
        if (!barbeariaRepository.existsById(barbeariaId)) {
            throw new EntityNotFoundException("Barbearia não encontrada.");
        }
        return agendamentoRepository.findAllByBarbeariaId(barbeariaId, pageable);
    }

    @Transactional
    public Agendamento cadastrarAgendamentoAdmin(UUID barbeariaId, DadosCadastroAgendamento dados, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoAgendamento(barbeariaId, usuarioAutenticado);
        return validarDadosAgendamento(barbeariaId, dados);
    }

    @Transactional
    public Agendamento validarDadosAgendamento(UUID barbeariaId, DadosCadastroAgendamento dados) {
        DateTimeFormatter formatador = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        Barbearia barbearia = barbeariaRepository.findById(barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));

        validadores.stream().forEach(validador -> validador.validarAgendamento(barbeariaId, dados));

        var barbeiro = usuariosRepository.getReferenceById(dados.barbeiroId());
        var cliente = usuariosRepository.getReferenceById(dados.clienteId());
        var servico = servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(dados.servicoId(), barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Serviço não encontrado ou inativo para esta barbearia."));

        boolean barbeiroVinculado = barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(
                barbeariaId,
                barbeiro.getId(),
                ROLES_ATENDIMENTO
        );
        if (!barbeiroVinculado) {
            throw new ValidacaoException("O barbeiro selecionado não possui vínculo ativo como barbeiro ou admin nesta barbearia.");
        }

        garantirVinculoClienteNaBarbearia(barbearia, cliente);

        LocalDateTime finalTime = dados.dataHoraInicio().plusMinutes(servico.getDuracaoEmMinutos());

        Agendamento agendamento = new Agendamento(
                null,
                dados.dataHoraInicio(),
                finalTime,
                StatusAgendamento.AGENDADO,
                barbeiro,
                cliente,
                servico,
                barbearia
        );

        agendamentoRepository.save(agendamento);

        if (emailService != null) {
            DadosEmail emailSucesso = new DadosEmail(
                    "gustavinnsilva93@gmail.com",
                    "Agendamento realizado com sucesso!",
                    "Olá, " + agendamento.getCliente().getNome().toUpperCase() + "!\n Seu agendamento com o barbeiro " + agendamento.getBarbeiro().getNome().toUpperCase() + " foi confirmado! Segue abaixo as informações detalhadas: \n\nData e hora de início: " + formatador.format(agendamento.getDataHoraInicio()) + "\nData e hora estimada de finalização: " + formatador.format(agendamento.getDataHoraFinal()) + "\n\nLhe aguardamos até lá! \n\nAtenciosamente,\nBarberSync System."
            );
            emailService.sendEmail(emailSucesso);
        }

        return agendamento;
    }

    @Transactional
    public Agendamento validarAgendamentoConcluido(UUID barbeariaId, Long id, UsuarioAutenticado usuarioAutenticado) {
        var agendamentoExistente = buscarAgendamentoNaBarbearia(barbeariaId, id);

        if (isClienteRestrito(usuarioAutenticado, barbeariaId)
                && !agendamentoExistente.getCliente().getId().equals(usuarioAutenticado.getUsuarioId())) {
            throw new ValidacaoException("ACESSO NEGADO: Você não pode concluir o agendamento de outra pessoa.");
        }

        if (agendamentoExistente.getStatusAgendamento() != StatusAgendamento.AGENDADO) {
            throw new ValidacaoException("Agendamento inválido para conclusão - Status inválido para alteração.");
        }

        agendamentoExistente.setStatusAgendamento(StatusAgendamento.CONCLUIDO);

        agendamentoRepository.save(agendamentoExistente);

        return agendamentoExistente;
    }

    @Transactional
    public Agendamento cancelarAgendamento(UUID barbeariaId, Long id, UsuarioAutenticado usuarioAutenticado) {
        var agendamento = buscarAgendamentoNaBarbearia(barbeariaId, id);

        if (agendamento.getStatusAgendamento() == StatusAgendamento.CONCLUIDO) {
            throw new ValidacaoException("Agendamento não pode ser cancelado pois já está concluído.");
        }

        if (isClienteRestrito(usuarioAutenticado, barbeariaId)) {
            if (!agendamento.getCliente().getId().equals(usuarioAutenticado.getUsuarioId())) {
                throw new ValidacaoException("ACESSO NEGADO: Você não pode cancelar o agendamento de outra pessoa.");
            }

            int antecedenciaMin = (agendamento.getBarbearia() != null
                    && agendamento.getBarbearia().getTempoAntecedenciaCancelamento() != null)
                    ? agendamento.getBarbearia().getTempoAntecedenciaCancelamento()
                    : ANTECEDENCIA_CANCELAMENTO_PADRAO_MIN;

            if (agendamento.getDataHoraInicio().isBefore(LocalDateTime.now().plusMinutes(antecedenciaMin))) {
                throw new ValidacaoException("PRAZO DE CANCELAMENTO EXPIRADO: Apenas agendamentos com mais de "
                        + antecedenciaMin
                        + " minutos de antecedência podem ser cancelados. Contate a barbearia diretamente.");
            }
        }

        agendamento.setStatusAgendamento(StatusAgendamento.CANCELADO);
        agendamentoRepository.save(agendamento);

        return agendamento;
    }

    @Transactional
    public void excluirAgendamento(UUID barbeariaId, Long id, UsuarioAutenticado usuarioAutenticado) {
        validarAcessoGestaoAgendamento(barbeariaId, usuarioAutenticado);
        var agendamento = buscarAgendamentoNaBarbearia(barbeariaId, id);

        if (agendamento.getStatusAgendamento() == StatusAgendamento.CONCLUIDO) {
            throw new ValidacaoException("Agendamento concluído não pode ser excluído.");
        }

        agendamentoRepository.delete(agendamento);
    }

    private Agendamento buscarAgendamentoNaBarbearia(UUID barbeariaId, Long id) {
        return agendamentoRepository.findByIdAndBarbeariaId(id, barbeariaId)
                .orElseThrow(() -> new EntityNotFoundException("Agendamento não encontrado para esta barbearia."));
    }

    private void garantirVinculoClienteNaBarbearia(Barbearia barbearia, Usuario cliente) {
        var vinculoExistente = barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbearia.getId(), cliente.getId());
        if (vinculoExistente.isPresent()) {
            if (!Boolean.TRUE.equals(vinculoExistente.get().getAtivo())) {
                throw new ValidacaoException("Cliente está inativo nesta barbearia.");
            }
            return;
        }

        BarbeariaUsuario novoVinculo = new BarbeariaUsuario();
        novoVinculo.setBarbearia(barbearia);
        novoVinculo.setUsuario(cliente);
        novoVinculo.setRole(Roles.CLIENTE);
        novoVinculo.setAtivo(true);
        barbeariaUsuarioRepository.save(novoVinculo);
    }

    private void validarAcessoGestaoAgendamento(UUID barbeariaId, UsuarioAutenticado usuarioAutenticado) {
        if (usuarioAutenticado == null) {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isBsAdmin = auth != null && auth.getAuthorities().stream()
                    .anyMatch(a -> "BS_ADMIN".equals(a.getAuthority()));
            if (isBsAdmin) {
                return;
            }
            throw new AccessDeniedException("ACESSO NEGADO: Usuário não autenticado para gerenciar agendamentos desta barbearia.");
        }
        if (usuarioAutenticado.isBsAdmin()) {
            return;
        }
        boolean autorizadoNaBarbearia = barbeariaUsuarioRepository
                .existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(barbeariaId, usuarioAutenticado.getUsuarioId(), ROLES_ATENDIMENTO);

        if (!autorizadoNaBarbearia) {
            throw new AccessDeniedException("ACESSO NEGADO: Você não tem permissão para gerenciar agendamentos desta barbearia.");
        }
    }

    private boolean isClienteRestrito(UsuarioAutenticado usuarioAutenticado, UUID barbeariaId) {
        if (usuarioAutenticado == null || usuarioAutenticado.isBsAdmin()) {
            return false;
        }
        if (barbeariaId.equals(usuarioAutenticado.getBarbeariaId()) && usuarioAutenticado.getRoleNaBarbearia() != null) {
            return usuarioAutenticado.isClienteNaBarbearia();
        }
        return barbeariaUsuarioRepository
                .findByBarbeariaIdAndUsuarioIdAndAtivoTrue(barbeariaId, usuarioAutenticado.getUsuarioId())
                .map(vinculo -> vinculo.getRole() == Roles.CLIENTE)
                .orElse(true);
    }
}
