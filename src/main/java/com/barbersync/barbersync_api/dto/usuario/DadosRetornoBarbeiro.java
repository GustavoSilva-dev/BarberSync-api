package com.barbersync.barbersync_api.dto.usuario;

import com.barbersync.barbersync_api.model.Barbeiro;
import jakarta.validation.Valid;
import com.barbersync.barbersync_api.model.enums.Roles;

public record DadosRetornoBarbeiro(
        String nome,
        String email,
        String telefone,
        String cpf,
        Roles acesso
) {
    public DadosRetornoBarbeiro(Barbeiro barbeiro) {
        this(barbeiro.getUsuario().getNome(), barbeiro.getUsuario().getEmail(), barbeiro.getTelefone(), barbeiro.getCpf(), barbeiro.getUsuario().getRole());
    }
}
