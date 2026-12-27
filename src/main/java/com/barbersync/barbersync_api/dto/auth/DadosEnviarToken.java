package com.barbersync.barbersync_api.dto.auth;

public record DadosEnviarToken(
        String token
) {
    public DadosEnviarToken(String token){
        this.token = token;
    }
}
