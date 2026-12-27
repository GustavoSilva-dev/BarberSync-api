package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.Servico;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ServicoRepository extends JpaRepository<Servico, Long> {
    Page<Servico> findAllByAtivoTrue(Pageable paginacao);
    Optional<Servico> findByIdAndAtivoTrue(Long id);
    Page<Servico> findAllByBarbeariaIdAndAtivoTrue(UUID barbeariaId, Pageable paginacao);
    Optional<Servico> findByIdAndBarbeariaIdAndAtivoTrue(Long id, UUID barbeariaId);
}
