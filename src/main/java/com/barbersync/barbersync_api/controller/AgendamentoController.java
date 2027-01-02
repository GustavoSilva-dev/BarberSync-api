package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.agendamento.AgendamentoClientSide;
import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.dto.agendamento.DadosRetornoAgendamento;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.AgendamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/barbearias/{barbeariaId}/agendamentos")
public class AgendamentoController {

    @Autowired
    private AgendamentoService service;

    @GetMapping
    @Operation(
            summary = "Listar AGENDAMENTOS da barbearia",
            description = "Endpoint para listar todos os agendamentos da barbearia especificada no path (cancelados, agendados e concluídos)."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    public Page<DadosRetornoAgendamento> listarAgendamentos(
            @PathVariable UUID barbeariaId,
            @PageableDefault(size = 10) Pageable page
    ) {
        return service.listarAgendamentos(barbeariaId, page).map(DadosRetornoAgendamento::new);
    }

    @PostMapping("/admin-side")
    @Operation(
            summary = "Criar novo AGENDAMENTO - Feito por ADMIN ou BARBEIRO",
            description = "Endpoint POST para criar novos agendamentos na barbearia, com validadores de negócio, realizado pelo ADMIN ou BARBEIRO responsável."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN', 'BARBEIRO')")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cadastrarAgendamentoAdmin(
            @PathVariable UUID barbeariaId,
            @RequestBody @Valid DadosCadastroAgendamento dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        var agendamento = service.cadastrarAgendamentoAdmin(barbeariaId, dados, usuarioAutenticado);
        var uri = uriBuilder.path("/barbearias/{barbeariaId}/agendamentos/{id}")
                .buildAndExpand(barbeariaId, agendamento.getId())
                .toUri();

        return ResponseEntity.created(uri).body(new DadosRetornoAgendamento(agendamento));
    }

    @PostMapping("/client-side")
    @Operation(
            summary = "Criar novo AGENDAMENTO - Feito por CLIENTE",
            description = "Endpoint POST para criar novos agendamentos na barbearia, realizado pelo usuário autenticado, coletando o ID pelo Spring Security."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cadastrarAgendamentoCliente(
            @PathVariable UUID barbeariaId,
            @RequestBody @Valid AgendamentoClientSide dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        DadosCadastroAgendamento dadosCadastro = new DadosCadastroAgendamento(
                dados.dataHoraInicio(),
                dados.barbeiroId(),
                usuarioAutenticado.getUsuarioId(),
                dados.servicoId()
        );

        var agendamento = service.validarDadosAgendamento(barbeariaId, dadosCadastro);
        var uri = uriBuilder.path("/barbearias/{barbeariaId}/agendamentos/{id}")
                .buildAndExpand(barbeariaId, agendamento.getId())
                .toUri();

        return ResponseEntity.created(uri).body(new DadosRetornoAgendamento(agendamento));
    }

    @PatchMapping("/concluir/{id}")
    @Operation(
            summary = "Concluir AGENDAMENTO",
            description = "Endpoint PATCH para concluir um agendamento da barbearia. Disponível para usuários autenticados."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> alterarAgendamentoConcluido(
            @PathVariable UUID barbeariaId,
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var agendamentoExistente = service.validarAgendamentoConcluido(barbeariaId, id, usuarioAutenticado);

        return ResponseEntity.ok().body(new DadosRetornoAgendamento(agendamentoExistente));
    }

    @PatchMapping("/cancelar/{id}")
    @Operation(
            summary = "Cancelar AGENDAMENTO",
            description = "Endpoint PATCH para cancelar um agendamento da barbearia, respeitando o tempo mínimo de antecedência para clientes."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cancelarAgendamento(
            @PathVariable UUID barbeariaId,
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var agendamento = service.cancelarAgendamento(barbeariaId, id, usuarioAutenticado);
        return ResponseEntity.ok().body(new DadosRetornoAgendamento(agendamento));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Excluir AGENDAMENTO",
            description = "Endpoint DELETE para excluir um agendamento da barbearia. Disponível apenas para BARBEIRO, ADMIN ou BS_ADMIN."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'BARBEIRO', 'ADMIN')")
    @Transactional
    public ResponseEntity<Void> excluirAgendamento(
            @PathVariable UUID barbeariaId,
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        service.excluirAgendamento(barbeariaId, id, usuarioAutenticado);
        return ResponseEntity.noContent().build();
    }
}
