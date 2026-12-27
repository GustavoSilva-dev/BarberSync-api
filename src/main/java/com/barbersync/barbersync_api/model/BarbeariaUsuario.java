package com.barbersync.barbersync_api.model;

import com.barbersync.barbersync_api.model.enums.Roles;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "barbearia_usuarios",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_barbearia_usuarios_barbearia_usuario",
                columnNames = {"barbearia_id", "usuario_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BarbeariaUsuario extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barbearia_id", nullable = false)
    private Barbearia barbearia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Roles role;

    @Column(nullable = false)
    private Boolean ativo = true;
}
