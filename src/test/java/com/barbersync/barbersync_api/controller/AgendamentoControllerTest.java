package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.exception.ValidacaoException;
import com.barbersync.barbersync_api.model.Agendamento;
import com.barbersync.barbersync_api.model.Barbearia;
import com.barbersync.barbersync_api.model.Servico;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.StatusAgendamento;
import com.barbersync.barbersync_api.repository.AgendamentoRepository;
import com.barbersync.barbersync_api.repository.ServicoRepository;
import com.barbersync.barbersync_api.services.AgendamentoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.AutoConfigureJsonTesters;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureJsonTesters
class AgendamentoControllerTest {

    private static final UUID BARBEARIA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @MockitoBean
    private AgendamentoRepository agendamentoRepository;

    @MockitoBean
    private ServicoRepository servicoRepository;

    @MockitoBean
    private AgendamentoService agendamentoService;

    @Autowired
    private JacksonTester<DadosCadastroAgendamento> dadosCadastroAgendamentoJacksonTester;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Deve retornar status 201 ao criar agendamento válido")
    @WithMockUser(authorities = "ADMIN")
    void criarAgendamentoStatus201() throws Exception {
        when(agendamentoService.cadastrarAgendamentoAdmin(eq(BARBEARIA_ID), any(), isNull()))
                .thenReturn(agendamento(StatusAgendamento.AGENDADO));

        mockMvc.perform(post("/barbearias/{barbeariaId}/agendamentos/admin-side", BARBEARIA_ID)
                .content(jsonCadastroAgendamento())
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Deve retornar status 200 ao concluir um agendamento")
    @WithMockUser(authorities = "ADMIN")
    void concluirAgendamentoStatus200() throws Exception {
        when(agendamentoService.validarAgendamentoConcluido(eq(BARBEARIA_ID), eq(1L), isNull()))
                .thenReturn(agendamento(StatusAgendamento.CONCLUIDO));

        mockMvc.perform(patch("/barbearias/{barbeariaId}/agendamentos/concluir/1", BARBEARIA_ID))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve retornar status 200 ao cancelar um agendamento")
    @WithMockUser(authorities = "ADMIN")
    void cancelarAgendamentoStatus200() throws Exception {
        when(agendamentoService.cancelarAgendamento(eq(BARBEARIA_ID), eq(1L), isNull()))
                .thenReturn(agendamento(StatusAgendamento.CANCELADO));

        mockMvc.perform(patch("/barbearias/{barbeariaId}/agendamentos/cancelar/1", BARBEARIA_ID))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve retornar status 204 ao excluir um agendamento")
    @WithMockUser(authorities = "ADMIN")
    void excluirAgendamentoStatus204() throws Exception {
        mockMvc.perform(delete("/barbearias/{barbeariaId}/agendamentos/1", BARBEARIA_ID))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Deve retornar status 400 ao dar erro de validação genérica")
    @WithMockUser(authorities = "ADMIN")
    void criarAgendamentoComBarbeiroInativoStatus400() throws Exception {
        when(agendamentoService.cadastrarAgendamentoAdmin(eq(BARBEARIA_ID), any(), isNull()))
                .thenThrow(new ValidacaoException("O usuário selecionado não possui vínculo ativo como barbeiro ou admin nesta barbearia."));

        mockMvc.perform(post("/barbearias/{barbeariaId}/agendamentos/admin-side", BARBEARIA_ID)
                        .content(jsonCadastroAgendamento())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    private String jsonCadastroAgendamento() throws Exception {
        var dados = new DadosCadastroAgendamento(
                LocalDateTime.parse("30/09/2026 13:00", DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                1L,
                2L,
                1L
        );

        return dadosCadastroAgendamentoJacksonTester.write(dados).getJson();
    }

    private Agendamento agendamento(StatusAgendamento status) {
        var barbearia = new Barbearia();
        barbearia.setId(BARBEARIA_ID);
        var barbeiro = new Usuario(1L, "Carlos", "senhateste", "barbeiro@gmail.com", "11999992222", "55599900011");
        var cliente = new Usuario(2L, "Gerson", "senhateste", "cliente@gmail.com", "11999993333", null);
        var servico = new Servico(1L, "Corte de Barba", "Corte de qualquer tipo diverso de barba",
                BigDecimal.valueOf(34.99), 60, true, barbearia);

        return new Agendamento(
                1L,
                LocalDateTime.of(2026, 9, 30, 13, 0),
                LocalDateTime.of(2026, 9, 30, 14, 0),
                status,
                barbeiro,
                cliente,
                servico,
                barbearia
        );
    }
}
