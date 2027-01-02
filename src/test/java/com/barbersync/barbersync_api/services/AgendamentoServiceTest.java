package com.barbersync.barbersync_api.services;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Agendamento;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    @Mock
    private UsuariosRepository usuariosRepository;

    @Mock
    private ServicoRepository servicoRepository;

    @Mock
    private AgendamentoRepository agendamentoRepository;

    @Mock
    private BarbeariaRepository barbeariaRepository;

    @Mock
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Mock
    private List<ValidadorAgendamento> validadores;

    @InjectMocks
    private AgendamentoService service;

    @Test
    @DisplayName("Deve validar, criar vínculo automático de cliente e salvar agendamento válido")
    void validarDadosAgendamentoDeveSalvarAgendamentoValidoECriarVinculoCliente() {
        var barbearia = barbearia();
        var dados = dadosCadastro(LocalDateTime.of(2026, 9, 30, 13, 0));
        var barbeiro = usuario(1L, "barbeiro@gmail.com");
        var cliente = usuario(2L, "cliente@gmail.com");
        var servico = servico(60, barbearia);

        when(barbeariaRepository.findById(barbearia.getId())).thenReturn(Optional.of(barbearia));
        when(validadores.stream()).thenReturn(List.<ValidadorAgendamento>of().stream());
        when(usuariosRepository.getReferenceById(1L)).thenReturn(barbeiro);
        when(usuariosRepository.getReferenceById(2L)).thenReturn(cliente);
        when(servicoRepository.findByIdAndBarbeariaIdAndAtivoTrue(1L, barbearia.getId())).thenReturn(Optional.of(servico));
        when(barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(
                eq(barbearia.getId()), eq(1L), any())).thenReturn(true);
        when(barbeariaUsuarioRepository.findByBarbeariaIdAndUsuarioId(barbearia.getId(), 2L))
                .thenReturn(Optional.empty());
        when(agendamentoRepository.save(any(Agendamento.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var resultado = service.validarDadosAgendamento(barbearia.getId(), dados);

        assertEquals(dados.dataHoraInicio(), resultado.getDataHoraInicio());
        assertEquals(LocalDateTime.of(2026, 9, 30, 14, 0), resultado.getDataHoraFinal());
        assertEquals(StatusAgendamento.AGENDADO, resultado.getStatusAgendamento());
        assertSame(barbeiro, resultado.getBarbeiro());
        assertSame(cliente, resultado.getCliente());
        assertSame(servico, resultado.getServico());

        ArgumentCaptor<BarbeariaUsuario> vinculoCaptor = ArgumentCaptor.forClass(BarbeariaUsuario.class);
        verify(barbeariaUsuarioRepository).save(vinculoCaptor.capture());
        assertEquals(Roles.CLIENTE, vinculoCaptor.getValue().getRole());
        assertTrue(vinculoCaptor.getValue().getAtivo());
        assertSame(cliente, vinculoCaptor.getValue().getUsuario());
        verify(agendamentoRepository).save(resultado);
    }

    @Test
    @DisplayName("Deve interromper a criação quando um validador rejeitar os dados")
    void validarDadosAgendamentoDevePropagarFalhaDoValidador() {
        var barbearia = barbearia();
        var dados = dadosCadastro(LocalDateTime.of(2026, 9, 30, 13, 0));
        var erro = new ValidacaoException("Conflito de horários identificado");
        var validador = org.mockito.Mockito.mock(ValidadorAgendamento.class);

        when(barbeariaRepository.findById(barbearia.getId())).thenReturn(Optional.of(barbearia));
        when(validadores.stream()).thenReturn(List.of(validador).stream());
        doThrow(erro).when(validador).validarAgendamento(barbearia.getId(), dados);

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.validarDadosAgendamento(barbearia.getId(), dados));

        assertSame(erro, excecao);
        verify(validador).validarAgendamento(barbearia.getId(), dados);
        verifyNoInteractions(usuariosRepository, servicoRepository, agendamentoRepository, barbeariaUsuarioRepository);
    }

    @Test
    @DisplayName("Deve concluir um agendamento que está agendado")
    void validarAgendamentoConcluidoDeveAlterarStatus() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var clienteAutenticado = autenticado(agendamento.getCliente(), Roles.CLIENTE, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));
        when(agendamentoRepository.save(agendamento)).thenReturn(agendamento);

        var resultado = service.validarAgendamentoConcluido(barbeariaId, 1L, clienteAutenticado);

        assertEquals(StatusAgendamento.CONCLUIDO, resultado.getStatusAgendamento());
        verify(agendamentoRepository).save(agendamento);
    }

    @Test
    @DisplayName("Deve rejeitar conclusão de agendamento de outro cliente")
    void validarAgendamentoConcluidoDeveFalharQuandoClienteNaoAssociado() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var outroCliente = autenticado(usuario(55L, "outro@gmail.com"), Roles.CLIENTE, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.validarAgendamentoConcluido(barbeariaId, 1L, outroCliente));

        assertEquals("ACESSO NEGADO: Você não pode concluir o agendamento de outra pessoa.", excecao.getMessage());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar conclusão de agendamento inexistente")
    void validarAgendamentoConcluidoDeveFalharQuandoNaoEncontrado() {
        var barbeariaId = UUID.randomUUID();
        var admin = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.validarAgendamentoConcluido(barbeariaId, 1L, admin));

        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar conclusão de agendamento que não está agendado")
    void validarAgendamentoConcluidoDeveFalharComStatusInvalido() {
        var agendamento = agendamento(StatusAgendamento.CANCELADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var admin = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.validarAgendamentoConcluido(barbeariaId, 1L, admin));

        assertEquals("Agendamento inválido para conclusão - Status inválido para alteração.", excecao.getMessage());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve cancelar agendamento de administrador")
    void cancelarAgendamentoDevePermitirAdministrador() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var administrador = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var resultado = service.cancelarAgendamento(barbeariaId, 1L, administrador);

        assertSame(agendamento, resultado);
        assertEquals(StatusAgendamento.CANCELADO, agendamento.getStatusAgendamento());
        verify(agendamentoRepository).save(agendamento);
    }

    @Test
    @DisplayName("Deve cancelar agendamento do próprio cliente com antecedência")
    void cancelarAgendamentoDevePermitirClienteAssociado() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        agendamento.setDataHoraInicio(LocalDateTime.now().plusHours(2));
        var clienteAutenticado = autenticado(agendamento.getCliente(), Roles.CLIENTE, barbeariaId);

        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var resultado = service.cancelarAgendamento(barbeariaId, 1L, clienteAutenticado);

        assertSame(agendamento, resultado);
        assertEquals(StatusAgendamento.CANCELADO, agendamento.getStatusAgendamento());
        verify(agendamentoRepository).save(agendamento);
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de agendamento inexistente")
    void cancelarAgendamentoDeveFalharQuandoNaoEncontrado() {
        var barbeariaId = UUID.randomUUID();
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.cancelarAgendamento(barbeariaId, 1L, autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId)));

        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de agendamento concluído")
    void cancelarAgendamentoDeveFalharQuandoConcluido() {
        var agendamento = agendamento(StatusAgendamento.CONCLUIDO);
        var barbeariaId = agendamento.getBarbearia().getId();
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.cancelarAgendamento(barbeariaId, 1L, autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId)));

        assertEquals("Agendamento não pode ser cancelado pois já está concluído.", excecao.getMessage());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de agendamento de outro cliente")
    void cancelarAgendamentoDeveFalharQuandoClienteNaoAssociado() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var outroCliente = autenticado(usuario(55L, "outro@gmail.com"), Roles.CLIENTE, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.cancelarAgendamento(barbeariaId, 1L, outroCliente));

        assertEquals("ACESSO NEGADO: Você não pode cancelar o agendamento de outra pessoa.", excecao.getMessage());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de cliente sem antecedência mínima")
    void cancelarAgendamentoDeveFalharSemAntecedencia() {
        var agendamento = agendamento(StatusAgendamento.AGENDADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        agendamento.setDataHoraInicio(LocalDateTime.now().plusMinutes(10));
        var clienteAutenticado = autenticado(agendamento.getCliente(), Roles.CLIENTE, barbeariaId);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.cancelarAgendamento(barbeariaId, 1L, clienteAutenticado));

        assertEquals("PRAZO DE CANCELAMENTO EXPIRADO: Apenas agendamentos com mais de 30 minutos de antecedência podem ser cancelados. Contate a barbearia diretamente.", excecao.getMessage());
        verify(agendamentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve excluir agendamento não concluído")
    void excluirAgendamentoDeveExcluirAgendamentoValido() {
        var agendamento = agendamento(StatusAgendamento.CANCELADO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var admin = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(eq(barbeariaId), eq(99L), any()))
                .thenReturn(true);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        service.excluirAgendamento(barbeariaId, 1L, admin);

        verify(agendamentoRepository).delete(agendamento);
    }

    @Test
    @DisplayName("Deve rejeitar exclusão de agendamento inexistente")
    void excluirAgendamentoDeveFalharQuandoNaoEncontrado() {
        var barbeariaId = UUID.randomUUID();
        var admin = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(eq(barbeariaId), eq(99L), any()))
                .thenReturn(true);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.excluirAgendamento(barbeariaId, 1L, admin));

        verify(agendamentoRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Deve rejeitar exclusão de agendamento concluído")
    void excluirAgendamentoDeveFalharQuandoConcluido() {
        var agendamento = agendamento(StatusAgendamento.CONCLUIDO);
        var barbeariaId = agendamento.getBarbearia().getId();
        var admin = autenticado(usuario(99L, "admin@gmail.com"), Roles.ADMIN, barbeariaId);
        when(barbeariaUsuarioRepository.existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(eq(barbeariaId), eq(99L), any()))
                .thenReturn(true);
        when(agendamentoRepository.findByIdAndBarbeariaId(1L, barbeariaId)).thenReturn(Optional.of(agendamento));

        var excecao = assertThrows(ValidacaoException.class,
                () -> service.excluirAgendamento(barbeariaId, 1L, admin));

        assertEquals("Agendamento concluído não pode ser excluído.", excecao.getMessage());
        verify(agendamentoRepository, never()).delete(any());
    }

    private DadosCadastroAgendamento dadosCadastro(LocalDateTime dataHoraInicio) {
        return new DadosCadastroAgendamento(dataHoraInicio, 1L, 2L, 1L);
    }

    private Barbearia barbearia() {
        var barbearia = new Barbearia();
        barbearia.setId(UUID.randomUUID());
        barbearia.setTempoAntecedenciaCancelamento(30);
        return barbearia;
    }

    private Agendamento agendamento(StatusAgendamento status) {
        var barbearia = barbearia();
        return new Agendamento(
                1L,
                LocalDateTime.now().plusHours(2),
                LocalDateTime.now().plusHours(3),
                status,
                usuario(1L, "barbeiro@gmail.com"),
                usuario(2L, "cliente@gmail.com"),
                servico(60, barbearia),
                barbearia
        );
    }

    private Servico servico(int duracaoEmMinutos, Barbearia barbearia) {
        return new Servico(1L, "Corte de Barba", "Corte de qualquer tipo diverso de barba",
                BigDecimal.valueOf(34.99), duracaoEmMinutos, true, barbearia);
    }

    private Usuario usuario(Long id, String email) {
        return new Usuario(id, "Gerson", "senhateste", email, "11999992222", null);
    }

    private UsuarioAutenticado autenticado(Usuario usuario, Roles role, UUID barbeariaId) {
        return new UsuarioAutenticado(usuario, BsRole.USER, barbeariaId, role);
    }
}
