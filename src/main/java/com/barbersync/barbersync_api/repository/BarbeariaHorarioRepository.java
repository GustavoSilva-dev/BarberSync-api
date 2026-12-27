package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.BarbeariaHorario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BarbeariaHorarioRepository extends JpaRepository<BarbeariaHorario, Long> {

    List<BarbeariaHorario> findByBarbeariaId(UUID barbeariaId);

    Optional<BarbeariaHorario> findByBarbeariaIdAndDiaSemana(UUID barbeariaId, DayOfWeek diaSemana);

    void deleteByBarbeariaId(UUID barbeariaId);
}
