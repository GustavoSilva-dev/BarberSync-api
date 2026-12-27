package com.barbersync.barbersync_api.controller;

import com.barbersync.barbersync_api.dto.DadosHealth;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping
    @Operation(
            summary = "Verificar saúde da aplicação",
            description = "Endpoint GET público utilizado para liveness/healthcheck da API BarberSync."
    )
    public ResponseEntity<DadosHealth> checkHealth() {
        return ResponseEntity.ok(new DadosHealth("UP", "barbersync-api", Instant.now()));
    }
}
