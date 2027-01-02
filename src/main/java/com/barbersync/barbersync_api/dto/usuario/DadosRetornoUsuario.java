package com.barbersync.barbersync_api.dto.usuario;

import com.barbersync.barbersync_api.dto.auth.DadosVinculoResumo;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;

import java.util.List;

public record DadosRetornoUsuario(
        Long id,
        String nome,
        String email,
        String telefone,
        String cpf,
        BsRole bsRole,
        List<DadosVinculoResumo> barbearias
) {
    public DadosRetornoUsuario(Usuario usuario, BsRole bsRole, List<DadosVinculoResumo> barbearias) {
        this(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getCpf(),
                bsRole != null ? bsRole : BsRole.USER,
                barbearias
        );
    }
}
