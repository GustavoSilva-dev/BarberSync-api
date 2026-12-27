package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.Barbearia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BarbeariaRepository extends JpaRepository<Barbearia, UUID> {
}
