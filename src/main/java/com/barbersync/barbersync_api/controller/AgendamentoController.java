package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.agendamento.AgendamentoClientSide;
import com.barbersync.barbersync_api.dto.agendamento.DadosCadastroAgendamento;
import com.barbersync.barbersync_api.dto.agendamento.DadosRetornoAgendamento;
import com.barbersync.barbersync_api.repository.ClienteRepository;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.AgendamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.persistence.EntityNotFoundException;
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

@RestController
@RequestMapping("/agendamentos")
public class AgendamentoController {

    @Autowired
    private AgendamentoService service;

    @Autowired
    private ClienteRepository clienteRepository;

    @GetMapping
    @Operation(
            summary = "Listar todos AGENDAMENTOS",
            description = "Endpoint para listar todos os agendamentos existentes (cancelados, agendados e concluídos), filtrados pela barbearia quando o header X-Barbearia-Id é enviado."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    public Page<DadosRetornoAgendamento> listarAgendamentos(@PageableDefault(size = 10) Pageable page) {
        return service.listarAgendamentos(page).map(DadosRetornoAgendamento::new);
    }

    @PostMapping("/admin-side")
    @Operation(
            summary = "Criar novo AGENDAMENTO - Feito por ADMIN ou BARBEIRO",
            description = "Endpoint POST para criar novos agendamentos, com validadores de negócio, realizado pessoalmente pelo ADMIN ou pelo BARBEIRO responsável."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN', 'BARBEIRO')")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cadastrarAgendamentoAdmin(@RequestBody @Valid DadosCadastroAgendamento dados, UriComponentsBuilder uriBuilder) {
        var agendamento = service.validarDadosAgendamento(dados);
        var uri = uriBuilder.path("/agendamentos/{id}").buildAndExpand(agendamento.getId()).toUri();

        return ResponseEntity.created(uri).body(new DadosRetornoAgendamento(agendamento));
    }

    @PostMapping("/client-side")
    @Operation(
            summary = "Criar novo AGENDAMENTO - Feito por CLIENTE",
            description = "Endpoint POST para criar novos agendamentos, realizado pelo CLIENTE logado, coletando ID pelo Spring Security."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAuthority('CLIENTE')")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cadastrarAgendamentoCliente(
            @RequestBody @Valid AgendamentoClientSide dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        var clienteAutenticado = clienteRepository.findByUsuarioEmail(usuarioAutenticado.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("Perfil de cliente não encontrado para este usuário."));

        DadosCadastroAgendamento dadosCadastro = new DadosCadastroAgendamento(
                dados.dataHoraInicio(),
                dados.barbeiroId(),
                clienteAutenticado.getId(),
                dados.servicoId()
        );

        var agendamento = service.validarDadosAgendamento(dadosCadastro);
        var uri = uriBuilder.path("/agendamentos/{id}").buildAndExpand(agendamento.getId()).toUri();

        return ResponseEntity.created(uri).body(new DadosRetornoAgendamento(agendamento));
    }

    @PatchMapping("/concluir/{id}")
    @Operation(
            summary = "Concluir AGENDAMENTO",
            description = "Endpoint PATCH para concluir um agendamento. Disponível para todos os usuários autenticados."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> alterarAgendamentoConcluido(@PathVariable Long id) {
        var agendamentoExistente = service.validarAgendamentoConcluido(id);

        return ResponseEntity.ok().body(new DadosRetornoAgendamento(agendamentoExistente));
    }

    @PatchMapping("/cancelar/{id}")
    @Operation(
            summary = "Cancelar AGENDAMENTO",
            description = "Endpoint PATCH para cancelar um agendamento. Disponível para todos os usuários autenticados, respeitando o tempo mínimo de antecedência da barbearia para clientes."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<DadosRetornoAgendamento> cancelarAgendamento(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var agendamento = service.cancelarAgendamento(id, usuarioAutenticado);
        return ResponseEntity.ok().body(new DadosRetornoAgendamento(agendamento));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Excluir AGENDAMENTO",
            description = "Endpoint DELETE para excluir um agendamento. Disponível apenas para BARBEIRO, ADMIN ou BS_ADMIN."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'BARBEIRO', 'ADMIN')")
    @Transactional
    public ResponseEntity<Void> excluirAgendamento(@PathVariable Long id) {
        service.excluirAgendamento(id);
        return ResponseEntity.noContent().build();
    }
}
