package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.barbearia.DadosAlteracaoBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosAlteracaoVinculoBarbeariaUsuario;
import com.barbersync.barbersync_api.dto.barbearia.DadosCadastroBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosHorarioBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosRetornoBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosRetornoBarbeariaUsuario;
import com.barbersync.barbersync_api.dto.barbearia.DadosRetornoHorarioBarbearia;
import com.barbersync.barbersync_api.dto.barbearia.DadosVinculoBarbeariaUsuario;
import com.barbersync.barbersync_api.dto.servico.DadosAlterarServico;
import com.barbersync.barbersync_api.dto.servico.DadosCadastroServico;
import com.barbersync.barbersync_api.dto.servico.DadosRetornoServico;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.BarbeariaService;
import com.barbersync.barbersync_api.services.ServicoService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/barbearias")
public class BarbeariaController {

    @Autowired
    private BarbeariaService barbeariaService;

    @Autowired
    private ServicoService servicoService;

    @PostMapping
    @Transactional
    @Operation(
            summary = "Cadastrar nova barbearia (apenas BS_ADMIN)",
            description = "Endpoint POST para criar uma nova barbearia na plataforma BarberSync."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAuthority('BS_ADMIN')")
    public ResponseEntity<DadosRetornoBarbearia> cadastrarBarbearia(
            @RequestBody @Valid DadosCadastroBarbearia dados,
            UriComponentsBuilder uriBuilder
    ) {
        var barbearia = barbeariaService.cadastrarBarbearia(dados);
        var uri = uriBuilder.path("/barbearias/{id}").buildAndExpand(barbearia.getId()).toUri();
        return ResponseEntity.created(uri).body(new DadosRetornoBarbearia(barbearia));
    }

    @GetMapping
    @Operation(
            summary = "Listar barbearias cadastradas",
            description = "Endpoint GET paginado para listar todas as barbearias da plataforma."
    )
    public Page<DadosRetornoBarbearia> listarBarbearias(@PageableDefault(size = 10, sort = "nome") Pageable pageable) {
        return barbeariaService.listarBarbearias(pageable).map(DadosRetornoBarbearia::new);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar barbearia por ID",
            description = "Endpoint GET para obter detalhes de uma barbearia específica."
    )
    public ResponseEntity<DadosRetornoBarbearia> buscarBarbearia(@PathVariable UUID id) {
        var barbearia = barbeariaService.buscarPorId(id);
        return ResponseEntity.ok(new DadosRetornoBarbearia(barbearia));
    }

    @PutMapping("/{id}")
    @Transactional
    @Operation(
            summary = "Atualizar dados de uma barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint PUT para atualizar dados cadastrais, contato, endereço e configurações da barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public ResponseEntity<DadosRetornoBarbearia> alterarBarbearia(
            @PathVariable UUID id,
            @RequestBody @Valid DadosAlteracaoBarbearia dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var barbearia = barbeariaService.alterarBarbearia(id, dados, usuarioAutenticado);
        return ResponseEntity.ok(new DadosRetornoBarbearia(barbearia));
    }

    @DeleteMapping("/{id}")
    @Transactional
    @Operation(
            summary = "Excluir barbearia (apenas BS_ADMIN)",
            description = "Endpoint DELETE para remover uma barbearia da plataforma."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAuthority('BS_ADMIN')")
    public ResponseEntity<Void> excluirBarbearia(@PathVariable UUID id) {
        barbeariaService.excluirBarbearia(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/horarios")
    @Operation(
            summary = "Listar horários de funcionamento da barbearia",
            description = "Endpoint GET para consultar os horários de funcionamento cadastrados para a barbearia."
    )
    public ResponseEntity<List<DadosRetornoHorarioBarbearia>> listarHorarios(@PathVariable UUID id) {
        var horarios = barbeariaService.listarHorarios(id).stream()
                .map(DadosRetornoHorarioBarbearia::new)
                .toList();
        return ResponseEntity.ok(horarios);
    }

    @PutMapping("/{id}/horarios")
    @Transactional
    @Operation(
            summary = "Configurar horários de funcionamento da barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint PUT para cadastrar ou atualizar os horários de funcionamento por dia da semana."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public ResponseEntity<List<DadosRetornoHorarioBarbearia>> configurarHorarios(
            @PathVariable UUID id,
            @RequestBody List<@Valid DadosHorarioBarbearia> horarios,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var atualizados = barbeariaService.configurarHorarios(id, horarios, usuarioAutenticado).stream()
                .map(DadosRetornoHorarioBarbearia::new)
                .toList();
        return ResponseEntity.ok(atualizados);
    }

    @GetMapping("/{id}/usuarios")
    @Operation(
            summary = "Listar usuários vinculados à barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint GET paginado para listar os vínculos ativos de usuários da barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public Page<DadosRetornoBarbeariaUsuario> listarUsuariosDaBarbearia(
            @PathVariable UUID id,
            @PageableDefault(size = 10) Pageable pageable,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        return barbeariaService.listarUsuariosDaBarbearia(id, pageable, usuarioAutenticado)
                .map(DadosRetornoBarbeariaUsuario::new);
    }

    @PostMapping("/{id}/usuarios")
    @Transactional
    @Operation(
            summary = "Vincular usuário a uma barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint POST para associar um usuário existente a uma barbearia com um papel (ADMIN, BARBEIRO ou CLIENTE)."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public ResponseEntity<DadosRetornoBarbeariaUsuario> vincularUsuario(
            @PathVariable UUID id,
            @RequestBody @Valid DadosVinculoBarbeariaUsuario dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        var vinculo = barbeariaService.vincularUsuario(id, dados, usuarioAutenticado);
        var uri = uriBuilder.path("/barbearias/{id}/usuarios/{usuarioId}")
                .buildAndExpand(id, vinculo.getUsuario().getId())
                .toUri();
        return ResponseEntity.created(uri).body(new DadosRetornoBarbeariaUsuario(vinculo));
    }

    @PutMapping("/{id}/usuarios/{usuarioId}")
    @Transactional
    @Operation(
            summary = "Alterar vínculo de usuário na barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint PUT para atualizar o papel ou status de ativação do usuário na barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public ResponseEntity<DadosRetornoBarbeariaUsuario> alterarVinculoUsuario(
            @PathVariable UUID id,
            @PathVariable Long usuarioId,
            @RequestBody @Valid DadosAlteracaoVinculoBarbeariaUsuario dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var vinculo = barbeariaService.alterarVinculoUsuario(id, usuarioId, dados, usuarioAutenticado);
        return ResponseEntity.ok(new DadosRetornoBarbeariaUsuario(vinculo));
    }

    @DeleteMapping("/{id}/usuarios/{usuarioId}")
    @Transactional
    @Operation(
            summary = "Desativar vínculo de usuário na barbearia (BS_ADMIN ou ADMIN da barbearia)",
            description = "Endpoint DELETE (safe delete) para desativar o vínculo de um usuário em uma barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN')")
    public ResponseEntity<Void> desativarVinculoUsuario(
            @PathVariable UUID id,
            @PathVariable Long usuarioId,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        barbeariaService.desativarVinculoUsuario(id, usuarioId, usuarioAutenticado);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/servicos")
    @Operation(
            summary = "Listar serviços ativos da barbearia",
            description = "Endpoint GET paginado para listar todos os serviços ativos vinculados a uma barbearia."
    )
    public Page<DadosRetornoServico> listarServicosDaBarbearia(
            @PathVariable UUID id,
            @PageableDefault(size = 10, sort = "nome") Pageable paginacao
    ) {
        return servicoService.listarServicosAtivosPorBarbearia(id, paginacao)
                .map(DadosRetornoServico::new);
    }

    @PostMapping("/{id}/servicos")
    @Transactional
    @Operation(
            summary = "Cadastrar serviço na barbearia (BS_ADMIN, ADMIN ou BARBEIRO da barbearia)",
            description = "Endpoint POST para incluir um novo serviço vinculado à barbearia informada."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN', 'BARBEIRO')")
    public ResponseEntity<DadosRetornoServico> cadastrarServicoNaBarbearia(
            @PathVariable UUID id,
            @RequestBody @Valid DadosCadastroServico dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado,
            UriComponentsBuilder uriBuilder
    ) {
        var servico = servicoService.cadastrarServico(id, dados, usuarioAutenticado);
        var uri = uriBuilder.path("/barbearias/{id}/servicos/{servicoId}")
                .buildAndExpand(id, servico.getId())
                .toUri();
        return ResponseEntity.created(uri).body(new DadosRetornoServico(servico));
    }

    @PutMapping("/{id}/servicos/{servicoId}")
    @Transactional
    @Operation(
            summary = "Atualizar serviço da barbearia (BS_ADMIN, ADMIN ou BARBEIRO da barbearia)",
            description = "Endpoint PUT para editar dados de um serviço ativo pertencente à barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN', 'BARBEIRO')")
    public ResponseEntity<DadosRetornoServico> alterarServicoDaBarbearia(
            @PathVariable UUID id,
            @PathVariable Long servicoId,
            @RequestBody @Valid DadosAlterarServico dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        var servico = servicoService.alterarServico(id, servicoId, dados, usuarioAutenticado);
        return ResponseEntity.ok(new DadosRetornoServico(servico));
    }

    @DeleteMapping("/{id}/servicos/{servicoId}")
    @Transactional
    @Operation(
            summary = "Excluir serviço da barbearia (BS_ADMIN, ADMIN ou BARBEIRO da barbearia)",
            description = "Endpoint DELETE (safe delete) para desativar um serviço pertencente à barbearia."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAnyAuthority('BS_ADMIN', 'ADMIN', 'BARBEIRO')")
    public ResponseEntity<Void> excluirServicoDaBarbearia(
            @PathVariable UUID id,
            @PathVariable Long servicoId,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        servicoService.excluirServico(id, servicoId, usuarioAutenticado);
        return ResponseEntity.noContent().build();
    }
}
