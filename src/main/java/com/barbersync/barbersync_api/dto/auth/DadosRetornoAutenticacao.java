package com.barbersync.barbersync_api.dto.auth;

import com.barbersync.barbersync_api.model.enums.BsRole;

import java.util.List;

public record DadosRetornoAutenticacao(
        String tokenJWT,
        BsRole bsRole,
        List<DadosVinculoResumo> barbearias
) {
}
