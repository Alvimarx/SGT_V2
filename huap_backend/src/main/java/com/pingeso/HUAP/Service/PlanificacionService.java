package com.pingeso.HUAP.Service;

import com.pingeso.HUAP.DTO.PlanificacionAsignacionDTO;
import com.pingeso.HUAP.Entity.FuncionarioEntity;
import com.pingeso.HUAP.Entity.PuestoEntity;
import com.pingeso.HUAP.Entity.PlanificacionAsignacionEntity;
import com.pingeso.HUAP.Entity.PlanificacionEntity;
import com.pingeso.HUAP.Entity.PlantillaDiaEntity;
import com.pingeso.HUAP.Entity.PlantillaEntity;
import com.pingeso.HUAP.Entity.PlantillaTurnoEntity;
import com.pingeso.HUAP.Entity.ServicioEntity;
import com.pingeso.HUAP.Entity.TurnoEntity;
import com.pingeso.HUAP.Entity.ReubicacionEntity;
import com.pingeso.HUAP.Repository.FuncionarioRepository;
import com.pingeso.HUAP.Repository.PuestoRepository;
import com.pingeso.HUAP.Repository.PlanificacionRepository;
import com.pingeso.HUAP.Repository.PlantillaDiaRepository;
import com.pingeso.HUAP.Repository.PlantillaPosicionRepository;
import com.pingeso.HUAP.Repository.PlantillaRepository;
import com.pingeso.HUAP.Repository.ReubicacionRepository;
import com.pingeso.HUAP.Repository.ServicioRepository;
import com.pingeso.HUAP.Repository.TurnoRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * CRUD del contenedor de planificación (molde reutilizable de rotativas + funcionarios)
 * y generación de turnos a partir de él, expandiendo la secuencia real de cada rotativa
 * desde un lunes de inicio.
 */
@Service
@Transactional
public class PlanificacionService {

    private final PlanificacionRepository planificacionRepository;
    private final ServicioRepository servicioRepository;
    private final PlantillaRepository plantillaRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final PuestoRepository puestoRepository;
    private final PlantillaDiaRepository plantillaDiaRepository;
    private final TurnoRepository turnoRepository;
    private final ReubicacionRepository reubicacionRepository;
    private final HolidayService holidayService;
    private final PlantillaPosicionRepository plantillaPosicionRepository;

    public PlanificacionService(
            PlanificacionRepository planificacionRepository,
            ServicioRepository servicioRepository,
            PlantillaRepository plantillaRepository,
            FuncionarioRepository funcionarioRepository,
            PuestoRepository puestoRepository,
            PlantillaDiaRepository plantillaDiaRepository,
            TurnoRepository turnoRepository,
            ReubicacionRepository reubicacionRepository,
            HolidayService holidayService,
            PlantillaPosicionRepository plantillaPosicionRepository
    ) {
        this.planificacionRepository = planificacionRepository;
        this.servicioRepository = servicioRepository;
        this.plantillaRepository = plantillaRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.puestoRepository = puestoRepository;
        this.plantillaDiaRepository = plantillaDiaRepository;
        this.turnoRepository = turnoRepository;
        this.reubicacionRepository = reubicacionRepository;
        this.holidayService = holidayService;
        this.plantillaPosicionRepository = plantillaPosicionRepository;
    }

    // =========================================================
    // CRUD
    // =========================================================

    public PlanificacionEntity crearPlanificacion(Long idServicio, String nombre, List<PlanificacionAsignacionDTO> asignaciones) {
        ServicioEntity servicio = servicioRepository.findById(idServicio)
                .orElseThrow(() -> new RuntimeException("Servicio no encontrado con ID: " + idServicio));

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new RuntimeException("El nombre de la planificación no puede estar vacío");
        }

        if (planificacionRepository.existsByServicio_IdServicioAndNombre(idServicio, nombre)) {
            throw new RuntimeException("Ya existe una planificación con el nombre '" + nombre + "' en este servicio");
        }

        PlanificacionEntity plan = new PlanificacionEntity(servicio, nombre.trim());

        if (asignaciones != null) {
            for (PlanificacionAsignacionDTO dto : asignaciones) {
                plan.getAsignaciones().add(construirAsignacion(plan, dto, idServicio));
            }
        }

        return planificacionRepository.save(plan);
    }

    public PlanificacionEntity obtenerPlanificacion(Long idPlanificacion) {
        return planificacionRepository.findById(idPlanificacion)
                .orElseThrow(() -> new RuntimeException("Planificación no encontrada"));
    }

    public List<PlanificacionEntity> obtenerPlanificacionesPorServicio(Long idServicio) {
        return planificacionRepository.findByServicio_IdServicio(idServicio);
    }

    public PlanificacionEntity actualizarPlanificacion(Long idPlanificacion, String nombre, List<PlanificacionAsignacionDTO> asignaciones) {
        PlanificacionEntity plan = obtenerPlanificacion(idPlanificacion);
        Long idServicio = plan.getServicio().getIdServicio();

        if (nombre != null && !nombre.trim().isEmpty()) {
            if (planificacionRepository.existsByServicio_IdServicioAndNombreAndIdPlanificacionNot(idServicio, nombre, idPlanificacion)) {
                throw new RuntimeException("Ya existe una planificación con el nombre '" + nombre + "' en este servicio");
            }
            plan.setNombre(nombre.trim());
        }

        // Reemplaza por completo el conjunto de asignaciones.
        if (asignaciones != null) {
            plan.getAsignaciones().clear();
            planificacionRepository.flush();
            for (PlanificacionAsignacionDTO dto : asignaciones) {
                plan.getAsignaciones().add(construirAsignacion(plan, dto, idServicio));
            }
        }

        return planificacionRepository.save(plan);
    }

    // Hard-delete: las asignaciones se borran en cascada. Los turnos generados no
    // referencian la planificación, así que no hay conflicto de FK.
    public void eliminarPlanificacion(Long idPlanificacion) {
        planificacionRepository.delete(obtenerPlanificacion(idPlanificacion));
    }

    // =========================================================
    // GENERACIÓN DE TURNOS
    // =========================================================

    /** Firma legacy (controller existente): genera y persiste con horizonte = ciclo completo (LCM). */
    public Map<String, Object> generarTurnos(Long idPlanificacion, LocalDate fechaInicio) {
        return generarTurnos(idPlanificacion, fechaInicio, null, false);
    }

    /**
     * Generación v2 (It-A): expande TODAS las rotativas del molde con RotativaEngine
     * sobre un horizonte común (por defecto el ciclo completo = LCM de los ciclos),
     * resuelve el horario real por fecha (hábil vs sáb/dom/festivo, vía HolidayService),
     * y compone por precedencia: la rotativa de mayor prioridad absorbe los turnos
     * solapados del mismo puesto; cada absorción con funcionario genera una
     * ReubicacionEntity PENDIENTE (RF3). Con preview=true no persiste nada.
     *
     * Mantiene la regla previa: si el funcionario choca en horario con turnos ya
     * existentes (BD, cualquier servicio) o del propio lote, el turno se crea VACANTE.
     */
    public Map<String, Object> generarTurnos(Long idPlanificacion, LocalDate fechaInicio,
                                             Integer horizonteDias, boolean preview) {
        if (fechaInicio == null) throw new RuntimeException("Debe indicar la fecha de inicio.");

        PlanificacionEntity plan = obtenerPlanificacion(idPlanificacion);
        ServicioEntity servicio = plan.getServicio();

        // --- 1. Construir las asignaciones para el motor (cacheando secuencias por rotativa) ---
        Map<Long, List<PlantillaDiaEntity>> secuencias = new HashMap<>();
        List<RotativaEngine.Asignacion> asignaciones = new ArrayList<>();
        List<Integer> ciclos = new ArrayList<>();

        for (PlanificacionAsignacionEntity asignacion : plan.getAsignaciones()) {
            PlantillaEntity plantilla = asignacion.getPlantilla();
            if (plantilla == null || plantilla.isEliminado()) continue;
            if (asignacion.getPuesto() != null && asignacion.getPuesto().isEliminado()) continue;

            List<PlantillaDiaEntity> secuencia = secuencias.computeIfAbsent(
                    plantilla.getIdPlantilla(),
                    id -> plantillaDiaRepository.findByPlantilla_IdPlantillaOrderByDiaIndexAsc(id));

            FuncionarioEntity func = asignacion.getFuncionario();
            if (func != null && func.isEliminado()) func = null;

            var posicion = asignacion.getPlantillaPosicion();
            if (posicion != null && posicion.isEliminado()) posicion = null;

            asignaciones.add(new RotativaEngine.Asignacion(
                    plantilla, posicion, secuencia, func, asignacion.getPuesto()));
            ciclos.add(plantilla.getCicloDiasEfectivo());
        }

        // --- 2. Horizonte: explícito o ciclo completo (LCM) ---
        int horizonte = (horizonteDias != null && horizonteDias > 0)
                ? horizonteDias
                : RotativaEngine.lcm(ciclos);

        // --- 3. Expandir con horario real por fecha y componer por precedencia ---
        Predicate<LocalDate> esEspecial = d -> {
            DayOfWeek dow = d.getDayOfWeek();
            return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY || holidayService.isHoliday(d);
        };

        List<RotativaEngine.Candidato> candidatos =
                RotativaEngine.expandir(asignaciones, fechaInicio, horizonte, esEspecial);
        RotativaEngine.Composicion composicion = RotativaEngine.componer(candidatos);

        if (preview) {
            return construirPreview(composicion, horizonte, fechaInicio);
        }

        // --- 4. Persistir ganadores (vacante si el funcionario choca con BD o con el lote) ---
        int generados = 0, vacantesPorConflicto = 0;
        Map<Long, List<TurnoEntity>> creadosPorFuncionario = new HashMap<>();
        Map<RotativaEngine.Candidato, TurnoEntity> persistidos = new IdentityHashMap<>();

        for (RotativaEngine.Candidato c : composicion.ganadores()) {
            FuncionarioEntity func = c.funcionario();

            boolean enConflicto = func != null && hayChoqueHorario(
                    func.getIdFuncionario(), c.fechaInicio(), c.fechaFin(), c.horaInicio(), c.horaFin(),
                    creadosPorFuncionario.getOrDefault(func.getIdFuncionario(), List.of()));
            FuncionarioEntity funcAsignado = enConflicto ? null : func;
            if (enConflicto) vacantesPorConflicto++;

            TurnoEntity turno = TurnoEntity.builder()
                    .tipoTurno(c.tipo())
                    .diaInicioTurno(c.fechaInicio())
                    .diaFinalTurno(c.fechaFin())
                    .horaInicio(c.horaInicio())
                    .horaFin(c.horaFin())
                    .funcionario(funcAsignado)
                    .servicio(servicio)
                    .puesto(c.puesto())
                    .plantilla(c.plantilla())
                    .build();

            turnoRepository.save(turno);
            turnoRepository.flush(); // visible para el filtro grueso por BD del próximo chequeo
            persistidos.put(c, turno);
            if (funcAsignado != null) {
                creadosPorFuncionario.computeIfAbsent(funcAsignado.getIdFuncionario(), k -> new ArrayList<>()).add(turno);
            }
            generados++;
        }

        // --- 5. Reubicaciones por absorción (RF3): el desplazado no pierde horas en silencio ---
        int reubicaciones = 0;
        for (RotativaEngine.Absorcion abs : composicion.absorciones()) {
            if (abs.perdedor().funcionario() == null) continue; // slot sin persona: nada que reubicar

            ReubicacionEntity r = new ReubicacionEntity();
            r.setTurnoGanador(persistidos.get(abs.ganador()));
            r.setFuncionarioDesplazado(abs.perdedor().funcionario());
            r.setPlantillaOrigen(abs.perdedor().plantilla());
            r.setFechaOriginal(abs.perdedor().fechaInicio());
            r.setHorasCedidas(abs.perdedor().horas());
            r.setServicio(servicio);
            r.setNota("Absorbido por rotativa '" + abs.ganador().plantilla().getNombre()
                    + "' (prioridad " + abs.ganador().prioridad() + ")");
            reubicacionRepository.save(r);
            reubicaciones++;
        }

        Map<String, Object> res = new HashMap<>();
        res.put("generados", generados);
        res.put("vacantesPorConflicto", vacantesPorConflicto);
        res.put("absorciones", composicion.absorciones().size());
        res.put("reubicacionesCreadas", reubicaciones);
        res.put("horizonteDias", horizonte);
        return res;
    }

    /** Vista previa JSON del ciclo completo sin tocar la base (RF4). */
    private Map<String, Object> construirPreview(RotativaEngine.Composicion composicion,
                                                 int horizonte, LocalDate fechaInicio) {
        List<Map<String, Object>> turnos = new ArrayList<>();
        double totalHoras = 0;
        for (RotativaEngine.Candidato c : composicion.ganadores()) {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("fechaInicio", c.fechaInicio().toString());
            t.put("fechaFin", c.fechaFin().toString());
            t.put("horaInicio", c.horaInicio().toString());
            t.put("horaFin", c.horaFin().toString());
            t.put("horas", c.horas());
            t.put("rotativa", c.plantilla().getNombre());
            t.put("posicion", c.posicion() != null ? c.posicion().getNombre() : null);
            t.put("tipoTurno", c.tipo().getNombre());
            t.put("puesto", c.puesto() != null ? c.puesto().getNombre() : null);
            t.put("idFuncionario", c.funcionario() != null ? c.funcionario().getIdFuncionario() : null);
            t.put("funcionario", c.funcionario() != null
                    ? c.funcionario().getNombre() + " " + c.funcionario().getApelPat() : null);
            turnos.add(t);
            totalHoras += c.horas();
        }

        List<Map<String, Object>> absorciones = new ArrayList<>();
        for (RotativaEngine.Absorcion a : composicion.absorciones()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fechaOriginal", a.perdedor().fechaInicio().toString());
            m.put("rotativaCedida", a.perdedor().plantilla().getNombre());
            m.put("funcionarioDesplazado", a.perdedor().funcionario() != null
                    ? a.perdedor().funcionario().getNombre() + " " + a.perdedor().funcionario().getApelPat() : null);
            m.put("horasCedidas", a.perdedor().horas());
            m.put("rotativaGanadora", a.ganador().plantilla().getNombre());
            absorciones.add(m);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("preview", true);
        res.put("fechaInicio", fechaInicio.toString());
        res.put("horizonteDias", horizonte);
        res.put("totalTurnos", turnos.size());
        res.put("totalHoras", totalHoras);
        res.put("turnos", turnos);
        res.put("absorciones", absorciones);
        return res;
    }

    /**
     * Pre-chequeo (no persiste): devuelve los turnos del molde que chocarían en horario
     * con turnos ya existentes del funcionario en cualquier servicio.
     */
    public List<Map<String, Object>> detectarConflictos(Long idPlanificacion, LocalDate fechaInicio) {
        validarLunes(fechaInicio);
        PlanificacionEntity plan = obtenerPlanificacion(idPlanificacion);

        List<Map<String, Object>> conflictos = new ArrayList<>();

        for (PlanificacionAsignacionEntity asignacion : plan.getAsignaciones()) {
            //  filtrado por si pasan alguna entidad eliminada
            if (asignacion.getPlantilla() == null || asignacion.getPlantilla().isEliminado()) continue;
            if (asignacion.getPuesto() != null && asignacion.getPuesto().isEliminado()) continue;

            FuncionarioEntity func = asignacion.getFuncionario();
            if (func == null || func.isEliminado()) continue; // sin funcionario (o eliminado) no hay choque posible

            List<PlantillaDiaEntity> secuencia = plantillaDiaRepository
                    .findByPlantilla_IdPlantillaOrderByDiaIndexAsc(asignacion.getPlantilla().getIdPlantilla());

            for (PlantillaDiaEntity dia : secuencia) {
                PlantillaTurnoEntity tipo = dia.getPlantillaTurno();
                if (tipo == null || tipo.isEliminado()) continue;

                LocalDate fechaDia = fechaInicio.plusDays(dia.getDiaIndex());
                LocalTime hi = tipo.getHoraInicio();
                LocalTime hf = tipo.getHoraTermino();
                LocalDate diaFinal = !hf.isAfter(hi) ? fechaDia.plusDays(1) : fechaDia;

                TurnoEntity existente = primerTurnoQueSolapa(func.getIdFuncionario(), fechaDia, diaFinal, hi, hf);
                if (existente != null) {
                    Map<String, Object> c = new HashMap<>();
                    c.put("idFuncionario", func.getIdFuncionario());
                    c.put("nombreFuncionario", func.getNombre());
                    c.put("fecha", fechaDia.toString());
                    c.put("horaInicio", hi.toString());
                    c.put("horaFin", hf.toString());
                    c.put("nombreRotativa", asignacion.getPlantilla().getNombre());
                    c.put("servicioEnConflicto",
                            existente.getServicio() != null ? existente.getServicio().getNombre() : null);
                    conflictos.add(c);
                }
            }
        }

        return conflictos;
    }

    // =========================================================
    // AUXILIAR
    // =========================================================

    private void validarLunes(LocalDate fechaInicio) {
        if (fechaInicio == null) {
            throw new RuntimeException("Debe indicar la fecha de inicio.");
        }
        if (fechaInicio.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new RuntimeException("La fecha de inicio debe ser un lunes.");
        }
    }

    /** ¿El candidato choca en horario con un turno existente del funcionario (BD) o del lote? */
    private boolean hayChoqueHorario(Long idFuncionario, LocalDate ini, LocalDate fin, LocalTime hi, LocalTime hf,
                                     List<TurnoEntity> delLote) {
        if (primerTurnoQueSolapa(idFuncionario, ini, fin, hi, hf) != null) return true;
        LocalDateTime cIni = ini.atTime(hi), cFin = fin.atTime(hf);
        for (TurnoEntity t : delLote) {
            if (solapan(cIni, cFin, t.getDiaInicioTurno().atTime(t.getHoraInicio()),
                    t.getDiaFinalTurno().atTime(t.getHoraFin()))) {
                return true;
            }
        }
        return false;
    }

    /** Filtro grueso por fechas (cross-servicio) + afinado por horas; primer turno que solapa o null. */
    private TurnoEntity primerTurnoQueSolapa(Long idFuncionario, LocalDate ini, LocalDate fin, LocalTime hi, LocalTime hf) {
        LocalDateTime cIni = ini.atTime(hi), cFin = fin.atTime(hf);
        for (TurnoEntity t : turnoRepository.findConflictosByFuncionario(idFuncionario, ini, fin)) {
            LocalDateTime tIni = t.getDiaInicioTurno().atTime(t.getHoraInicio());
            LocalDateTime tFin = t.getDiaFinalTurno().atTime(t.getHoraFin());
            if (solapan(cIni, cFin, tIni, tFin)) return t;
        }
        return null;
    }

    /** Solape de dos intervalos [ini,fin) (tocarse en el borde no cuenta). */
    private boolean solapan(LocalDateTime aIni, LocalDateTime aFin, LocalDateTime bIni, LocalDateTime bFin) {
        return aIni.isBefore(bFin) && bIni.isBefore(aFin);
    }

    private PlanificacionAsignacionEntity construirAsignacion(PlanificacionEntity plan, PlanificacionAsignacionDTO dto, Long idServicio) {
        if (dto.getIdPlantilla() == null) {
            throw new RuntimeException("Cada asignación debe indicar una rotativa (idPlantilla)");
        }

        PlantillaEntity plantilla = plantillaRepository.findById(dto.getIdPlantilla())
                .orElseThrow(() -> new RuntimeException("Rotativa no encontrada: ID " + dto.getIdPlantilla()));
        if (plantilla.isEliminado()) {
            throw new RuntimeException("La rotativa seleccionada fue eliminada y no puede usarse.");
        }
        if (!plantilla.getServicio().getIdServicio().equals(idServicio)) {
            throw new RuntimeException("La rotativa '" + plantilla.getNombre() + "' no pertenece a este servicio.");
        }

        FuncionarioEntity funcionario = null;
        if (dto.getIdFuncionario() != null) {
            funcionario = funcionarioRepository.findById(dto.getIdFuncionario())
                    .orElseThrow(() -> new RuntimeException("Funcionario no encontrado: ID " + dto.getIdFuncionario()));
            if (funcionario.isEliminado()) {
                throw new RuntimeException("El funcionario seleccionado fue eliminado y no puede asignarse.");
            }
        }

        PuestoEntity puesto = null;
        if (dto.getIdPuesto() != null) {
            puesto = puestoRepository.findById(dto.getIdPuesto())
                    .orElseThrow(() -> new RuntimeException("Puesto no encontrado: ID " + dto.getIdPuesto()));
            if (puesto.isEliminado()) {
                throw new RuntimeException("El puesto seleccionado fue eliminado y no puede usarse.");
            }
            if (!puesto.getServicio().getIdServicio().equals(idServicio)) {
                throw new RuntimeException("El puesto '" + puesto.getNombre() + "' no pertenece a este servicio.");
            }
        }

        PlanificacionAsignacionEntity asignacion =
                new PlanificacionAsignacionEntity(plan, plantilla, funcionario, puesto);

        // Posición de la rotativa (RF2): debe pertenecer a la misma plantilla.
        if (dto.getIdPlantillaPosicion() != null) {
            var posicion = plantillaPosicionRepository.findById(dto.getIdPlantillaPosicion())
                    .orElseThrow(() -> new RuntimeException("Posición no encontrada: ID " + dto.getIdPlantillaPosicion()));
            if (posicion.isEliminado()) {
                throw new RuntimeException("La posición seleccionada fue eliminada y no puede usarse.");
            }
            if (!posicion.getPlantilla().getIdPlantilla().equals(plantilla.getIdPlantilla())) {
                throw new RuntimeException("La posición '" + posicion.getNombre()
                        + "' no pertenece a la rotativa '" + plantilla.getNombre() + "'.");
            }
            asignacion.setPlantillaPosicion(posicion);
        }

        return asignacion;
    }
}
