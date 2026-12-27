package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BarberSyncAdminRepository extends JpaRepository<BarberSyncAdmin, UUID> {

    Optional<BarberSyncAdmin> findByUsuarioId(Long usuarioId);

    Optional<BarberSyncAdmin> findByUsuarioEmail(String email);
}
