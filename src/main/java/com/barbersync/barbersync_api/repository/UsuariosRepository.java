package com.barbersync.barbersync_api.repository;

import com.barbersync.barbersync_api.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuariosRepository extends JpaRepository<Usuario, Long> {
}
