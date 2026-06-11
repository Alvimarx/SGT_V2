package com.pingeso.HUAP.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plantilla")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlantillaEntity {

    /**
     * Cómo se ancla el patrón al calendario (RF1):
     * - DIA_SEMANA: ciclo múltiplo de 7; dia_index 0 = lunes (comportamiento histórico).
     * - FECHA_INICIO: ciclo libre en días (ej. volante = 6); dia_index 0 = fecha de
     *   inicio de la generación, el ciclo corre fijo cruzando semanas y meses.
     */
    public enum Anclaje { DIA_SEMANA, FECHA_INICIO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plantilla")
    private Long idPlantilla;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_servicio", nullable = false)
    private ServicioEntity servicio;

    @Column(name = "nombre", nullable = false, length = 255)
    private String nombre;

    // Legacy (UI actual): se mantiene sincronizado como ceil(cicloDias/7) para anclaje semanal.
    @Column(name = "semanas", nullable = false)
    private Byte semanas;

    // Largo real del ciclo en DÍAS (RF1). Fuente de verdad para la generación.
    @Column(name = "ciclo_dias")
    private Integer cicloDias;

    @Enumerated(EnumType.STRING)
    @Column(name = "anclaje", length = 20)
    private Anclaje anclaje = Anclaje.DIA_SEMANA;

    // Precedencia entre rotativas (RF3): mayor gana (volante > fijos). Default 0.
    @Column(name = "prioridad")
    private Integer prioridad = 0;

    @Column(name = "eliminado", nullable = false)
    private boolean eliminado = false;

    /** Ciclo efectivo en días: cicloDias si está definido; si no, semanas*7 (legacy). */
    @Transient
    public int getCicloDiasEfectivo() {
        if (cicloDias != null && cicloDias > 0) return cicloDias;
        return (semanas != null ? semanas : 1) * 7;
    }

    @Transient
    public int getPrioridadEfectiva() {
        return prioridad != null ? prioridad : 0;
    }

    @Transient
    public Anclaje getAnclajeEfectivo() {
        return anclaje != null ? anclaje : Anclaje.DIA_SEMANA;
    }

    @JsonIgnore
    @OneToMany(mappedBy = "plantilla", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("diaIndex ASC")
    private List<PlantillaDiaEntity> secuenciaDias = new ArrayList<>();

    public PlantillaEntity(ServicioEntity servicio, String nombre, Byte semanas) {
        this.servicio = servicio;
        this.nombre = nombre;
        this.semanas = semanas;
    }
}
