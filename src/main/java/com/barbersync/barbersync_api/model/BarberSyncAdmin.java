package com.barbersync.barbersync_api.model;

import com.barbersync.barbersync_api.model.enums.BsRole;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "barbersync_admin")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BarberSyncAdmin {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "bs_role", nullable = false)
    private BsRole bsRole;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;
}
