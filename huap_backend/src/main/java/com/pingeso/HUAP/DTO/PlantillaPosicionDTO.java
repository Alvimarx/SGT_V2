package com.pingeso.HUAP.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Posición de una rotativa (RF2): nombre + desfase del patrón en días. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlantillaPosicionDTO {
    private Long idPlantillaPosicion;
    private String nombre;
    private int orden;
    private int desfaseDias;
}
