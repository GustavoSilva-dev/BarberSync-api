package com.barbersync.barbersync_api.security;

import java.util.UUID;

public final class BarbeariaContext {

    public static final String HEADER_BARBEARIA_ID = "X-Barbearia-Id";

    private static final ThreadLocal<UUID> CURRENT_BARBEARIA = new ThreadLocal<>();

    private BarbeariaContext() {
    }

    public static void setBarbeariaId(UUID barbeariaId) {
        CURRENT_BARBEARIA.set(barbeariaId);
    }

    public static UUID getBarbeariaId() {
        return CURRENT_BARBEARIA.get();
    }

    public static void clear() {
        CURRENT_BARBEARIA.remove();
    }
}
