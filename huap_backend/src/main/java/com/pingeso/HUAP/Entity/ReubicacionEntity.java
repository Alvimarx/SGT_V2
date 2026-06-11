package com.pingeso.HUAP.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Registro de una absorción por precedencia entre rotativas (RF3): cuando una
 * rotativa de mayor prioridad (ej. volante) "pasa por" el turno de otra (ej.
 * turno III), el funcionario desplazado no pierde sus horas en silencio: queda
 * una reubicación PENDIENTE que la jefatura resuelve asignándole un turno
 * alternativo (ej. domingo de la semana anterior / sábado de la siguiente).
 */
@Entity
@Table(name = "reubicacion")
@Getter
@Setter
@NoArgsConstructor
public class ReubicacionEntity {

    public enum Estado { PENDIENTE, RESUELTA, DESCARTADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reubicacion")
    private Long idReubicacion;

    // Turno materializado de la rotativa ganadora que absorbió el slot.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_turno_ganador")
    private TurnoEntity turnoGanador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_funcionario_desplazado", nullable = false)
    private FuncionarioEntity funcionarioDesplazado;

    // Rotativa que cedió el turno (para trazabilidad y conteo).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_plantilla_origen")
    private PlantillaEntity plantillaOrigen;

    @Column(name = "fecha_original", nullable = false)
    private LocalDate fechaOriginal;

    // Horas del turno cedido (para el conteo/compensación de It-B).
    @Column(name = "horas_cedidas")
    private Double horasCedidas;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private Estado estado = Estado.PENDIENTE;

    // Turno alternativo asignado al resolver (nullable mientras esté pendiente).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_turno_resolucion")
    private TurnoEntity turnoResolucion;

    @Column(name = "nota", length = 500)
    private String nota;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_servicio")
    private ServicioEntity servicio;
}
