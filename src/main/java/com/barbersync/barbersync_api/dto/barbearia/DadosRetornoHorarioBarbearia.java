package com.barbersync.barbersync_api.dto.barbearia;

import com.barbersync.barbersync_api.model.BarbeariaHorario;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

public record DadosRetornoHorarioBarbearia(
        Long id,
        UUID barbeariaId,
        DayOfWeek diaSemana,
        LocalTime horaAbertura,
        LocalTime horaFechamento,
        Boolean fechado
) {
    public DadosRetornoHorarioBarbearia(BarbeariaHorario horario) {
        this(
                horario.getId(),
                horario.getBarbearia().getId(),
                horario.getDiaSemana(),
                horario.getHoraAbertura(),
                horario.getHoraFechamento(),
                horario.getFechado()
        );
    }
}
