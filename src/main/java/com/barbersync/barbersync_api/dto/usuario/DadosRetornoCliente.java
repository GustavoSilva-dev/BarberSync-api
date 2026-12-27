package com.barbersync.barbersync_api.dto.usuario;

import com.barbersync.barbersync_api.model.Cliente;
import jakarta.validation.Valid;
import com.barbersync.barbersync_api.model.enums.Roles;

public record DadosRetornoCliente(
        String nome,
        String email,
        String telefone,
        Roles acesso
) {
    public DadosRetornoCliente(Cliente cliente) {
        this(cliente.getUsuario().getNome(), cliente.getUsuario().getEmail(), cliente.getTelefone(), Roles.CLIENTE);
    }
}
