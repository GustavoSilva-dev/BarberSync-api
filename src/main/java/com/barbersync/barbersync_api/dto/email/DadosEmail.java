package com.barbersync.barbersync_api.dto.email;

public record DadosEmail(
        String to,
        String subject,
        String body
) {
}
