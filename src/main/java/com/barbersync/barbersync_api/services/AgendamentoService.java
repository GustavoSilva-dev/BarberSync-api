package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.dto.email.DadosEmail;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.middlewares.EmailService;
import com.barbersync.barbersync_api.model.Agendamento;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.model.enums.StatusAgendamento;
import com.barbersync.barbersync_api.repository.AgendamentoRepository;
import com.barbersync.barbersync_api.repository.BarbeariaRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import com.barbersync.barbersync_api.security.BarbeariaContext;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.validators.ValidadorAgendamento;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    public Page<Agendamento> listarAgendamentos(Pageable pageable) {
        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        if (barbeariaId != null) {
            return agendamentoRepository.findAllByBarbeariaId(barbeariaId, pageable);
        }
        return agendamentoRepository.findAll(pageable);
    }

    @Transactional
    public Agendamento validarDadosAgendamento(DadosCadastroAgendamento dados) {
        DateTimeFormatter formatador = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        validadores.stream().forEach(validador -> validador.validarAgendamento(dados));

        var barbeiro = usuariosRepository.getReferenceById(dados.barbeiroId());
        var cliente = usuariosRepository.getReferenceById(dados.clienteId());
        var servico = servicoRepository.getReferenceById(dados.servicoId());

        Barbearia barbearia = resolverBarbeariaDoAgendamento(servico, barbeiro);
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
                    agendamento.getCliente().getEmail(),
                    "Agendamento realizado com sucesso!",
                    "Olá, " + agendamento.getCliente().getNome().toUpperCase() + "!\n Seu agendamento com o barbeiro " + agendamento.getBarbeiro().getNome().toUpperCase() + " foi confirmado! Segue abaixo as informações detalhadas: \n\nData e hora de início: " + formatador.format(agendamento.getDataHoraInicio()) + "\nData e hora estimada de finalização: " + formatador.format(agendamento.getDataHoraFinal()) + "\n\nLhe aguardamos até lá! \n\nAtenciosamente,\nBarberSync System."
            );
            emailService.sendEmail(emailSucesso);
        }

        return agendamento;
    }

    @Transactional
    public Agendamento validarAgendamentoConcluido(Long id) {
        var agendamentoExistente = buscarAgendamentoNoContexto(id);

        if (agendamentoExistente.getStatusAgendamento() != StatusAgendamento.AGENDADO) {
            throw new ValidacaoException("Agendamento inválido para conclusão - Status inválido para alteração.");
        }

        agendamentoExistente.setStatusAgendamento(StatusAgendamento.CONCLUIDO);

        agendamentoRepository.save(agendamentoExistente);

        return agendamentoExistente;
    }

    @Transactional
    public Agendamento cancelarAgendamento(Long id, UsuarioAutenticado usuarioAutenticado) {
        var agendamento = buscarAgendamentoNoContexto(id);

        if (agendamento.getStatusAgendamento() == StatusAgendamento.CONCLUIDO) {
            throw new ValidacaoException("Agendamento não pode ser cancelado pois já está concluído.");
        }

        if (isClienteRestrito(usuarioAutenticado, agendamento)) {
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
    public void excluirAgendamento(Long id) {
        var agendamento = buscarAgendamentoNoContexto(id);

        if (agendamento.getStatusAgendamento() == StatusAgendamento.CONCLUIDO) {
            throw new ValidacaoException("Agendamento concluído não pode ser excluído.");
        }

        agendamentoRepository.delete(agendamento);
    }

    private Agendamento buscarAgendamentoNoContexto(Long id) {
        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        return (barbeariaId != null
                ? agendamentoRepository.findByIdAndBarbeariaId(id, barbeariaId)
                : agendamentoRepository.findById(id))
                .orElseThrow(() -> new EntityNotFoundException("Agendamento não encontrado"));
    }

    private Barbearia resolverBarbeariaDoAgendamento(Servico servico, Usuario barbeiro) {
        UUID barbeariaId = BarbeariaContext.getBarbeariaId();
        Barbearia barbearia;

        if (barbeariaId != null) {
            barbearia = barbeariaRepository.findById(barbeariaId)
                    .orElseThrow(() -> new EntityNotFoundException("Barbearia não encontrada."));

            if (servico.getBarbearia() != null && !servico.getBarbearia().getId().equals(barbeariaId)) {
                throw new ValidacaoException("O serviço selecionado não pertence à barbearia informada.");
            }
        } else {
            barbearia = servico.getBarbearia();
        }

        if (barbearia != null && barbeariaUsuarioRepository != null) {
            boolean barbeiroVinculado = barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(
                    barbearia.getId(),
                    barbeiro.getId(),
                    ROLES_ATENDIMENTO
            );
            if (!barbeiroVinculado) {
                throw new ValidacaoException("O barbeiro selecionado não possui vínculo ativo como barbeiro ou admin nesta barbearia.");
            }
        }

        return barbearia;
    }

    private void garantirVinculoClienteNaBarbearia(Barbearia barbearia, Usuario cliente) {
        if (barbearia == null || barbeariaUsuarioRepository == null) {
            return;
        }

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

    private boolean isClienteRestrito(UsuarioAutenticado usuarioAutenticado, Agendamento agendamento) {
        if (usuarioAutenticado == null || usuarioAutenticado.isBsAdmin()) {
            return false;
        }
        if (usuarioAutenticado.getRoleNaBarbearia() != null) {
            return usuarioAutenticado.isClienteNaBarbearia();
        }
        if (agendamento.getBarbearia() != null && barbeariaUsuarioRepository != null) {
            return barbeariaUsuarioRepository
                    .findByBarbeariaIdAndUsuarioIdAndAtivoTrue(agendamento.getBarbearia().getId(), usuarioAutenticado.getUsuarioId())
                    .map(vinculo -> vinculo.getRole() == Roles.CLIENTE)
                    .orElse(true);
        }
        return false;
    }
}
