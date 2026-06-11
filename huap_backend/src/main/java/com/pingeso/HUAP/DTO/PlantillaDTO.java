package com.pingeso.HUAP.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlantillaDTO {
    private Long idPlantilla;
    private Long idServicio;
    private String nombreServicio;
    private String nombre;
    private Byte semanas;
    private List<PlantillaDiaDTO> secuenciaDias;

    // It-A (RF1-RF3): ciclo real en días, anclaje del patrón y precedencia.
    private Integer cicloDias;
    private String anclaje;      // DIA_SEMANA | FECHA_INICIO
    private Integer prioridad;
    private List<PlantillaPosicionDTO> posiciones;
}