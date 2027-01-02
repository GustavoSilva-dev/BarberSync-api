package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.enums.Roles;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BarbeariaUsuarioRepository extends JpaRepository<BarbeariaUsuario, UUID> {

    Optional<BarbeariaUsuario> findByBarbeariaIdAndUsuarioId(UUID barbeariaId, Long usuarioId);

    Optional<BarbeariaUsuario> findByBarbeariaIdAndUsuarioIdAndAtivoTrue(UUID barbeariaId, Long usuarioId);

    List<BarbeariaUsuario> findByUsuarioIdAndAtivoTrue(Long usuarioId);

    Page<BarbeariaUsuario> findByBarbeariaIdAndAtivoTrue(UUID barbeariaId, Pageable pageable);

    boolean existsByBarbeariaIdAndUsuarioId(UUID barbeariaId, Long usuarioId);

    boolean existsByBarbeariaIdAndUsuarioIdAndRoleAndAtivoTrue(UUID barbeariaId, Long usuarioId, Roles role);

    boolean existsByBarbeariaIdAndUsuarioIdAndRoleInAndAtivoTrue(UUID barbeariaId, Long usuarioId, Collection<Roles> roles);
}
