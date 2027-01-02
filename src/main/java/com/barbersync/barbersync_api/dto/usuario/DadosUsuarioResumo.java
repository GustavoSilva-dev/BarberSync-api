package com.barbersync.barbersync_api.dto.usuario;

import com.barbersync.barbersync_api.model.Usuario;

public record DadosUsuarioResumo(
        Long id,
        String nome,
        String email,
        String telefone
) {
    public DadosUsuarioResumo(Usuario usuario) {
        this(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone()
        );
    }
}
