package com.barbersync.barbersync_api.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Entity
@Table(
        name = "barbearia_horarios",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_barbearia_horarios_barbearia_dia",
                columnNames = {"barbearia_id", "dia_semana"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BarbeariaHorario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "barbearia_id", nullable = false)
    private Barbearia barbearia;

    @Enumerated(EnumType.STRING)
    @Column(name = "dia_semana", nullable = false)
    private DayOfWeek diaSemana;

    @Column(name = "hora_abertura")
    private LocalTime horaAbertura;

    @Column(name = "hora_fechamento")
    private LocalTime horaFechamento;

    @Column(nullable = false)
    private Boolean fechado = false;
}
