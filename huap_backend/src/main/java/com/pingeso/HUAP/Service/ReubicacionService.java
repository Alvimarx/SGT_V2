package com.pingeso.HUAP.Service;

import com.pingeso.HUAP.DTO.ReubicacionDTO;
import com.pingeso.HUAP.Entity.ReubicacionEntity;
import com.pingeso.HUAP.Entity.TurnoEntity;
import com.pingeso.HUAP.Repository.ReubicacionRepository;
import com.pingeso.HUAP.Repository.TurnoRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Gestión de reubicaciones (RF3): cuando una rotativa de mayor prioridad absorbe
 * el turno de otra, el funcionario desplazado queda PENDIENTE de reubicar. La
 * jefatura resuelve asignándole un turno alternativo VACANTE (ej. el domingo de
 * la semana anterior o el sábado de la siguiente) o descarta con nota.
 */
@Service
@Transactional
public class ReubicacionService {

    private final ReubicacionRepository reubicacionRepository;
    private final TurnoRepository turnoRepository;

    public ReubicacionService(ReubicacionRepository reubicacionRepository,
                              TurnoRepository turnoRepository) {
        this.reubicacionRepository = reubicacionRepository;
        this.turnoRepository = turnoRepository;
    }

    public List<ReubicacionDTO> listarPorServicio(Long idServicio, ReubicacionEntity.Estado estado) {
        List<ReubicacionEntity> lista = (estado != null)
                ? reubicacionRepository.findByServicio_IdServicioAndEstadoOrderByFechaOriginalAsc(idServicio, estado)
                : reubicacionRepository.findByServicio_IdServicioOrderByFechaOriginalAsc(idServicio);
        return lista.stream().map(this::toDTO).toList();
    }

    /**
     * Resuelve la reubicación asignando al funcionario desplazado un turno VACANTE.
     * Valida que el turno exista, no tenga funcionario y no choque con otros turnos
     * del desplazado.
     */
    public ReubicacionDTO resolver(Long idReubicacion, Long idTurnoAlternativo) {
        ReubicacionEntity r = obtener(idReubicacion);
        if (r.getEstado() != ReubicacionEntity.Estado.PENDIENTE) {
            throw new RuntimeException("La reubicación ya fue " + r.getEstado().name().toLowerCase() + ".");
        }

        TurnoEntity turno = turnoRepository.findById(idTurnoAlternativo)
                .orElseThrow(() -> new RuntimeException("Turno alternativo no encontrado: " + idTurnoAlternativo));
        if (turno.getFuncionario() != null) {
            throw new RuntimeException("El turno alternativo ya tiene un funcionario asignado.");
        }

        Long idFuncionario = r.getFuncionarioDesplazado().getIdFuncionario();
        boolean choca = turnoRepository
                .findConflictosByFuncionario(idFuncionario, turno.getDiaInicioTurno(), turno.getDiaFinalTurno())
                .stream()
                .anyMatch(t -> !t.getIdTurno().equals(turno.getIdTurno()));
        if (choca) {
            throw new RuntimeException("El funcionario ya tiene un turno en ese rango de fechas.");
        }

        turno.setFuncionario(r.getFuncionarioDesplazado());
        turnoRepository.save(turno);

        r.setTurnoResolucion(turno);
        r.setEstado(ReubicacionEntity.Estado.RESUELTA);
        return toDTO(reubicacionRepository.save(r));
    }

    public ReubicacionDTO descartar(Long idReubicacion, String nota) {
        ReubicacionEntity r = obtener(idReubicacion);
        if (r.getEstado() != ReubicacionEntity.Estado.PENDIENTE) {
            throw new RuntimeException("La reubicación ya fue " + r.getEstado().name().toLowerCase() + ".");
        }
        r.setEstado(ReubicacionEntity.Estado.DESCARTADA);
        if (nota != null && !nota.isBlank()) {
            r.setNota((r.getNota() != null ? r.getNota() + " | " : "") + "Descartada: " + nota.trim());
        }
        return toDTO(reubicacionRepository.save(r));
    }

    private ReubicacionEntity obtener(Long id) {
        return reubicacionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reubicación no encontrada: " + id));
    }

    private ReubicacionDTO toDTO(ReubicacionEntity r) {
        ReubicacionDTO dto = new ReubicacionDTO();
        dto.setIdReubicacion(r.getIdReubicacion());
        dto.setEstado(r.getEstado().name());
        dto.setFechaOriginal(r.getFechaOriginal() != null ? r.getFechaOriginal().toString() : null);
        dto.setHorasCedidas(r.getHorasCedidas());
        dto.setNota(r.getNota());

        if (r.getFuncionarioDesplazado() != null) {
            dto.setIdFuncionarioDesplazado(r.getFuncionarioDesplazado().getIdFuncionario());
            dto.setFuncionarioDesplazado(r.getFuncionarioDesplazado().getNombre()
                    + " " + r.getFuncionarioDesplazado().getApelPat());
        }
        if (r.getServicio() != null) {
            dto.setIdServicio(r.getServicio().getIdServicio());
        }
        if (r.getPlantillaOrigen() != null) {
            dto.setRotativaOrigen(r.getPlantillaOrigen().getNombre());
        }
        if (r.getTurnoGanador() != null) {
            dto.setIdTurnoGanador(r.getTurnoGanador().getIdTurno());
            if (r.getTurnoGanador().getPlantilla() != null) {
                dto.setRotativaGanadora(r.getTurnoGanador().getPlantilla().getNombre());
            }
        }
        if (r.getTurnoResolucion() != null) {
            dto.setIdTurnoResolucion(r.getTurnoResolucion().getIdTurno());
            dto.setFechaResolucion(r.getTurnoResolucion().getDiaInicioTurno() != null
                    ? r.getTurnoResolucion().getDiaInicioTurno().toString() : null);
        }
        return dto;
    }
}
