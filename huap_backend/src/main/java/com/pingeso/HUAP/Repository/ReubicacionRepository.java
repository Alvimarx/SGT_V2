package com.pingeso.HUAP.Repository;

import com.pingeso.HUAP.Entity.ReubicacionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReubicacionRepository extends JpaRepository<ReubicacionEntity, Long> {

    List<ReubicacionEntity> findByServicio_IdServicioAndEstadoOrderByFechaOriginalAsc(
            Long idServicio, ReubicacionEntity.Estado estado);

    List<ReubicacionEntity> findByServicio_IdServicioOrderByFechaOriginalAsc(Long idServicio);

    List<ReubicacionEntity> findByFuncionarioDesplazado_IdFuncionarioAndEstado(
            Long idFuncionario, ReubicacionEntity.Estado estado);
}
