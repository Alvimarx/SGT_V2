package com.pingeso.HUAP.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

/**
 * Posición dentro de una rotativa (RF2): "urgenciólogo 1", "primer ayudante",
 * "sala 2", etc. Todas las posiciones comparten el patrón de la rotativa
 * (plantilla_secuencia_dias) pero pueden correrlo desplazado `desfaseDias`
 * (el equipo rota por las posiciones con offset).
 */
@Entity
@Table(
    name = "plantilla_posicion",
    uniqueConstraints = @UniqueConstraint(columnNames = {"id_plantilla", "nombre"})
)
@Getter
@Setter
@NoArgsConstructor
public class PlantillaPosicionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plantilla_posicion")
    private Long idPlantillaPosicion;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_plantilla", nullable = false)
    private PlantillaEntity plantilla;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "orden", nullable = false)
    private int orden;

    // Desplazamiento del patrón en días para esta posición (default 0).
    @Column(name = "desfase_dias", nullable = false)
    private int desfaseDias = 0;

    @Column(name = "eliminado", nullable = false)
    private boolean eliminado = false;

    public PlantillaPosicionEntity(PlantillaEntity plantilla, String nombre, int orden, int desfaseDias) {
        this.plantilla = plantilla;
        this.nombre = nombre;
        this.orden = orden;
        this.desfaseDias = desfaseDias;
    }
}
