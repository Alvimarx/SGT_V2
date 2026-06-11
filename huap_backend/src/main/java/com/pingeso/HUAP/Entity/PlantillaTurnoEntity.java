package com.pingeso.HUAP.Entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(
    name = "plantilla_turno",
    uniqueConstraints = @UniqueConstraint(columnNames = {"id_servicio", "nombre"}) // Evita que haya dos tipos de turno con el mismo nombre dentro del mismo servicio
)
@Getter
@Setter
@NoArgsConstructor
public class PlantillaTurnoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plantilla_turno")
    private Long idPlantillaTurno;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    // Horario en día HÁBIL (lunes a viernes no festivo).
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_termino", nullable = false)
    private LocalTime horaTermino;

    // Horario en día ESPECIAL (sábado, domingo o festivo). Null = igual al hábil.
    // Regla del dominio (RF5): el inicio se resuelve según el tipo de día de la
    // FECHA DE INICIO y el término según el tipo de día de la FECHA DE TÉRMINO.
    // Así un diurno en festivo es 09:00-20:00 (11 h) y el nocturno cuya mañana
    // siguiente es festiva termina 09:00 (13 h), manteniendo continuidad.
    @Column(name = "hora_inicio_especial")
    private LocalTime horaInicioEspecial;

    @Column(name = "hora_fin_especial")
    private LocalTime horaFinEspecial;

    /** Hora de inicio efectiva según si la fecha de inicio es especial. */
    public LocalTime resolverHoraInicio(boolean inicioEsEspecial) {
        if (inicioEsEspecial && horaInicioEspecial != null) return horaInicioEspecial;
        return horaInicio;
    }

    /** Hora de término efectiva según si la fecha de término es especial. */
    public LocalTime resolverHoraFin(boolean finEsEspecial) {
        if (finEsEspecial && horaFinEspecial != null) return horaFinEspecial;
        return horaTermino;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_servicio", nullable = false)
    private ServicioEntity servicio;

    @Column(name = "eliminado", nullable = false)
    private boolean eliminado = false;

    public PlantillaTurnoEntity(String nombre, ServicioEntity servicio, LocalTime horaInicio, LocalTime horaTermino) {
        this.nombre = nombre;
        this.servicio = servicio;
        this.horaInicio = horaInicio;
        this.horaTermino = horaTermino;
    }
}
