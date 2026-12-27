package com.barbersync.barbersync_api.model;

import com.barbersync.barbersync_api.model.embeddable.Contato;
import com.barbersync.barbersync_api.model.embeddable.Endereco;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "barbearias")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Barbearia extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String nome;

    private String cnpj;

    @Column(name = "logo_url")
    private String logoUrl;

    @Embedded
    private Contato contato;

    @Embedded
    private Endereco endereco;

    private String timezone;

    @Column(name = "tempo_antecedencia_cancelamento")
    private Integer tempoAntecedenciaCancelamento;

    @Column(name = "intervalo_slot_min")
    private Integer intervaloSlotMin;
}
