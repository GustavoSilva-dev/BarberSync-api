package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.auth.DadosLogin;
import com.barbersync.barbersync_api.dto.auth.DadosRetornoAutenticacao;
import com.barbersync.barbersync_api.dto.auth.DadosVinculoResumo;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.security.TokenService;
import com.barbersync.barbersync_api.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AutenticacaoController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @PostMapping("/login")
    @Operation(
            summary = "Autenticar usuário no BarberSync",
            description = "Endpoint POST unificado para autenticar um usuário por email e senha, retornando token JWT, papel global (bsRole) e as barbearias vinculadas."
    )
    public ResponseEntity<DadosRetornoAutenticacao> autenticar(@RequestBody @Valid DadosLogin dados) {
        var token = new UsernamePasswordAuthenticationToken(dados.email(), dados.senha());
        var autenticacao = authenticationManager.authenticate(token);
        var principal = (UsuarioAutenticado) autenticacao.getPrincipal();

        var tokenJWT = tokenService.gerarToken(principal.getUsuario(), principal.getBsRole());
        var barbearias = barbeariaUsuarioRepository.findByUsuarioIdAndAtivoTrue(principal.getUsuarioId())
                .stream()
                .map(DadosVinculoResumo::new)
                .toList();

        return ResponseEntity.ok(new DadosRetornoAutenticacao(tokenJWT, principal.getBsRole(), barbearias));
    }
}
