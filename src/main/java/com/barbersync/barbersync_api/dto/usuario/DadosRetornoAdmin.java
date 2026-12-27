package com.barbersync.barbersync_api.dto.usuario;

import com.barbersync.barbersync_api.model.Admin;
import jakarta.validation.Valid;
import com.barbersync.barbersync_api.model.enums.Roles;

public record DadosRetornoAdmin(
        String nome,
        String email,
        Roles acesso
) {
    public DadosRetornoAdmin(Admin admin) {
        this(admin.getUsuario().getNome(), admin.getUsuario().getEmail(), Roles.ADMIN);
    }
}
