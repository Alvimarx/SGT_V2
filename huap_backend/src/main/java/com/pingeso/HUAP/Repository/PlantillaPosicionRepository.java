package com.pingeso.HUAP.Repository;

import com.pingeso.HUAP.Entity.PlantillaPosicionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlantillaPosicionRepository extends JpaRepository<PlantillaPosicionEntity, Long> {

    List<PlantillaPosicionEntity> findByPlantilla_IdPlantillaAndEliminadoFalseOrderByOrdenAsc(Long idPlantilla);

    boolean existsByPlantilla_IdPlantillaAndEliminadoFalse(Long idPlantilla);
}
