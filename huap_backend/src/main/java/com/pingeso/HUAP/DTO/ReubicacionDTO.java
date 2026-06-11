package com.pingeso.HUAP.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Reubicación pendiente/resuelta por absorción de precedencia (RF3). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReubicacionDTO {
    private Long idReubicacion;
    private String estado;
    private String fechaOriginal;
    private Double horasCedidas;
    private String nota;

    private Long idFuncionarioDesplazado;
    private String funcionarioDesplazado;

    private Long idServicio;
    private String rotativaOrigen;

    // Turno de la rotativa ganadora que absorbió el slot.
    private Long idTurnoGanador;
    private String rotativaGanadora;

    // Turno alternativo asignado al resolver (null si pendiente/descartada).
    private Long idTurnoResolucion;
    private String fechaResolucion;
}
