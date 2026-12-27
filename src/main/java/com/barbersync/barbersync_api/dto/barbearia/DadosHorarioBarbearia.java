package com.barbersync.barbersync_api.dto.barbearia;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record DadosHorarioBarbearia(
        @NotNull(message = "O campo diaSemana é obrigatório.")
        DayOfWeek diaSemana,

        LocalTime horaAbertura,

        LocalTime horaFechamento,

        @NotNull(message = "O campo fechado é obrigatório.")
        Boolean fechado
) {
}
