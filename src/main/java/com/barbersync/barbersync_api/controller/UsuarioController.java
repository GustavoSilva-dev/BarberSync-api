package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.usuario.DadosAlteracaoUsuario;
import com.barbersync.barbersync_api.dto.usuario.DadosCadastroUsuario;
import com.barbersync.barbersync_api.dto.usuario.DadosRetornoUsuario;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import com.barbersync.barbersync_api.services.UsuarioService;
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

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @PostMapping
    @Transactional
    @Operation(
            summary = "Cadastrar usuário no BarberSync",
            description = "Endpoint POST para cadastrar um usuário na plataforma BarberSync."
    )
    public ResponseEntity<DadosRetornoUsuario> cadastrarUsuario(
            @RequestBody @Valid DadosCadastroUsuario dados,
            UriComponentsBuilder uriBuilder
    ) {
        var usuario = usuarioService.cadastrarUsuario(dados);
        var uri = uriBuilder.path("/usuarios/{id}").buildAndExpand(usuario.id()).toUri();
        return ResponseEntity.created(uri).body(usuario);
    }

    @GetMapping("/authenticate-me")
    @Operation(
            summary = "Obter dados do usuário autenticado",
            description = "Endpoint GET para retornar os dados cadastrais, papel global (bsRole) e vínculos de barbearia do usuário autenticado pelo token JWT."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DadosRetornoUsuario> autenticarUsuario(@AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado) {
        var usuario = usuarioService.obterUsuarioAutenticado(usuarioAutenticado);
        return ResponseEntity.ok(usuario);
    }

    @GetMapping
    @Operation(
            summary = "Listar usuários da plataforma (apenas BS_ADMIN)",
            description = "Endpoint GET paginado para listar todos os usuários cadastrados no BarberSync."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAuthority('BS_ADMIN')")
    public Page<DadosRetornoUsuario> listarUsuarios(@PageableDefault(size = 10, sort = "nome") Pageable pageable) {
        return usuarioService.listarUsuarios(pageable);
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Buscar usuário por ID (próprio usuário ou BS_ADMIN)",
            description = "Endpoint GET para obter os dados de um usuário específico."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DadosRetornoUsuario> buscarUsuario(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        return ResponseEntity.ok(usuarioService.buscarPorId(id, usuarioAutenticado));
    }

    @PutMapping("/{id}")
    @Transactional
    @Operation(
            summary = "Atualizar usuário (próprio usuário ou BS_ADMIN)",
            description = "Endpoint PUT para atualizar nome, email ou senha do usuário."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DadosRetornoUsuario> alterarUsuario(
            @PathVariable Long id,
            @RequestBody @Valid DadosAlteracaoUsuario dados,
            @AuthenticationPrincipal UsuarioAutenticado usuarioAutenticado
    ) {
        return ResponseEntity.ok(usuarioService.alterarUsuario(id, dados, usuarioAutenticado));
    }

    @DeleteMapping("/{id}")
    @Transactional
    @Operation(
            summary = "Excluir usuário (apenas BS_ADMIN)",
            description = "Endpoint DELETE para remover um usuário da plataforma."
    )
    @SecurityRequirement(name = "bearer-key")
    @PreAuthorize("hasAuthority('BS_ADMIN')")
    public ResponseEntity<Void> excluirUsuario(@PathVariable Long id) {
        usuarioService.excluirUsuario(id);
        return ResponseEntity.noContent().build();
    }
}
