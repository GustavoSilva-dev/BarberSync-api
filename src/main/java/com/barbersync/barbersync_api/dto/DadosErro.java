package com.barbersync.barbersync_api.dto;

public record DadosErro(
        String message
) {
    public DadosErro(String message){
        this.message = message;
    }
}
