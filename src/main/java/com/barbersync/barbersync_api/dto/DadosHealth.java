package com.barbersync.barbersync_api.dto;

import java.time.Instant;

public record DadosHealth(
        String status,
        String service,
        Instant timestamp
) {
}
