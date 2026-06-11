package com.pingeso.HUAP.Service;

import com.pingeso.HUAP.Entity.FuncionarioEntity;
import com.pingeso.HUAP.Entity.PlantillaDiaEntity;
import com.pingeso.HUAP.Entity.PlantillaEntity;
import com.pingeso.HUAP.Entity.PlantillaPosicionEntity;
import com.pingeso.HUAP.Entity.PlantillaTurnoEntity;
import com.pingeso.HUAP.Entity.PuestoEntity;
import com.pingeso.HUAP.Entity.ServicioEntity;
import com.pingeso.HUAP.Service.RotativaEngine.Asignacion;
import com.pingeso.HUAP.Service.RotativaEngine.Candidato;
import com.pingeso.HUAP.Service.RotativaEngine.Composicion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD del motor de rotativas (It-A, E2). Casos del dominio HUAP:
 * volante cada 6 días, fijo semanal, LCM, horas por tipo de día
 * (diurno festivo 11 h, nocturno que amanece en festivo 13 h),
 * absorción por precedencia y desfase de posiciones.
 *
 * Calendario de referencia: junio 2026 (2026-06-01 es lunes).
 * Festivo simulado: lunes 2026-06-29 (San Pedro y San Pablo).
 */
class RotativaEngineTest {

    private static final LocalDate LUNES_1_JUNIO = LocalDate.of(2026, 6, 1);
    private static final LocalDate FERIADO_LUNES_29 = LocalDate.of(2026, 6, 29);

    /** Especial = sábado, domingo o el festivo simulado. */
    private static final Predicate<LocalDate> ESPECIAL = d ->
            d.getDayOfWeek() == DayOfWeek.SATURDAY
                    || d.getDayOfWeek() == DayOfWeek.SUNDAY
                    || d.equals(FERIADO_LUNES_29);

    // =====================================================================
    // Fábricas de datos (entidades como POJOs, sin Spring ni BD)
    // =====================================================================

    private final ServicioEntity servicio = ServicioEntity.builder()
            .idServicio(1L).nombre("Urgencia").build();

    private PlantillaTurnoEntity tipoDiurno() {
        PlantillaTurnoEntity t = new PlantillaTurnoEntity("Diurno", servicio,
                LocalTime.of(8, 0), LocalTime.of(20, 0));
        t.setHoraInicioEspecial(LocalTime.of(9, 0)); // sáb/dom/festivo parte 09:00
        return t;
    }

    private PlantillaTurnoEntity tipoNocturno() {
        PlantillaTurnoEntity t = new PlantillaTurnoEntity("Nocturno", servicio,
                LocalTime.of(20, 0), LocalTime.of(8, 0));
        t.setHoraFinEspecial(LocalTime.of(9, 0)); // si amanece en especial, sale 09:00 (13 h)
        return t;
    }

    private PlantillaEntity rotativa(String nombre, int cicloDias,
                                     PlantillaEntity.Anclaje anclaje, int prioridad) {
        PlantillaEntity p = new PlantillaEntity(servicio, nombre, (byte) Math.max(1, cicloDias / 7));
        p.setCicloDias(cicloDias);
        p.setAnclaje(anclaje);
        p.setPrioridad(prioridad);
        return p;
    }

    /** Patrón como arreglo posicional: tipos[i] = tipo del día i (null = libre). */
    private List<PlantillaDiaEntity> patron(PlantillaEntity plantilla, PlantillaTurnoEntity... tipos) {
        List<PlantillaDiaEntity> secuencia = new ArrayList<>();
        for (int i = 0; i < tipos.length; i++) {
            secuencia.add(new PlantillaDiaEntity(plantilla, i, tipos[i]));
        }
        return secuencia;
    }

    private FuncionarioEntity funcionario(long id, String nombre) {
        return FuncionarioEntity.builder().idFuncionario(id).nombre(nombre).apelPat("Test").build();
    }

    private PuestoEntity puesto(long id, String nombre) {
        return PuestoEntity.builder().idPuesto(id).nombre(nombre).servicio(servicio).build();
    }

    // =====================================================================
    // LCM (RF4)
    // =====================================================================

    @Test
    @DisplayName("LCM: volante de 6 días + semanal de 7 → ciclo completo de 42 días")
    void lcmDeCiclos() {
        assertEquals(42, RotativaEngine.lcm(List.of(6, 7)));
        assertEquals(28, RotativaEngine.lcm(List.of(28, 14, 7)));
        assertEquals(6, RotativaEngine.lcm(List.of(6)));
        assertEquals(1, RotativaEngine.lcm(List.of())); // sin ciclos → 1 día
    }

    // =====================================================================
    // Volante: ciclo de 6 días anclado a fecha (RF1)
    // =====================================================================

    @Test
    @DisplayName("Volante 6 días (día+noche y 4 libres) genera 14 turnos en 42 días, cruzando el mes")
    void volanteCada6Dias() {
        PlantillaEntity volante = rotativa("Volante", 6, PlantillaEntity.Anclaje.FECHA_INICIO, 10);
        PlantillaTurnoEntity d = tipoDiurno(), n = tipoNocturno();
        List<PlantillaDiaEntity> secuencia = patron(volante, d, n, null, null, null, null);

        List<Candidato> turnos = RotativaEngine.expandir(
                List.of(new Asignacion(volante, null, secuencia, funcionario(1, "Vol"), puesto(1, "Urg 1"))),
                LUNES_1_JUNIO, 42, ESPECIAL);

        assertEquals(14, turnos.size(), "7 vueltas del ciclo × (1 día + 1 noche)");

        // El par día+noche cae cada 6 días: 1-2 jun, 7-8 jun, 13-14 jun, ..., 1-2 jul (cruza el mes).
        assertEquals(LocalDate.of(2026, 6, 1), turnos.get(0).fechaInicio());
        assertEquals(LocalDate.of(2026, 6, 7), turnos.get(2).fechaInicio());
        assertEquals(LocalDate.of(2026, 7, 1), turnos.get(10).fechaInicio(), "el ciclo cruza al mes siguiente sin reiniciarse");

        // Nocturno cruza medianoche: fechaFin = día siguiente.
        Candidato nocturno1 = turnos.get(1);
        assertEquals(LocalDate.of(2026, 6, 2), nocturno1.fechaInicio());
        assertEquals(LocalDate.of(2026, 6, 3), nocturno1.fechaFin());
    }

    @Test
    @DisplayName("Volante con día+noche EN EL MISMO DÍA del ciclo (dos turnos seguidos): dos bloques por vuelta")
    void volanteDiaYNocheElMismoDia() {
        PlantillaEntity volante = rotativa("Volante", 6, PlantillaEntity.Anclaje.FECHA_INICIO, 10);
        PlantillaTurnoEntity d = tipoDiurno(), n = tipoNocturno();

        // Mismo dia_index (0) con DOS tipos: el patrón real visto en la BD (día y noche seguidos).
        List<PlantillaDiaEntity> secuencia = new ArrayList<>();
        secuencia.add(new PlantillaDiaEntity(volante, 0, d));
        secuencia.add(new PlantillaDiaEntity(volante, 0, n));
        for (int i = 1; i < 6; i++) secuencia.add(new PlantillaDiaEntity(volante, i, null));

        List<Candidato> turnos = RotativaEngine.expandir(
                List.of(new Asignacion(volante, null, secuencia, funcionario(1, "Vol"), puesto(1, "P"))),
                LUNES_1_JUNIO, 12, ESPECIAL);

        assertEquals(4, turnos.size(), "2 vueltas × (día + noche el mismo día)");
        // Vuelta 1: D y N parten el 1 de junio; la N termina el 2 a las 08:00 (hábil).
        assertEquals(LocalDate.of(2026, 6, 1), turnos.get(0).fechaInicio());
        assertEquals(LocalDate.of(2026, 6, 1), turnos.get(1).fechaInicio());
        assertEquals(LocalDate.of(2026, 6, 2), turnos.get(1).fechaFin());
        // Cobertura continua de 24 h: D 08-20 + N 20-08.
        assertEquals(24.0, turnos.get(0).horas() + turnos.get(1).horas());
        // Vuelta 2: el 7 de junio (domingo): D parte 09:00 (11 h) y N termina lunes 08:00 (12 h).
        assertEquals(LocalDate.of(2026, 6, 7), turnos.get(2).fechaInicio());
        assertEquals(11.0, turnos.get(2).horas());
        assertEquals(12.0, turnos.get(3).horas());
    }

    // =====================================================================
    // Fijo semanal anclado a día de semana (RF1, anclaje DIA_SEMANA)
    // =====================================================================

    @Test
    @DisplayName("Fijo de miércoles cae SIEMPRE en miércoles aunque la generación no parta en lunes")
    void fijoMiercolesConInicioNoLunes() {
        PlantillaEntity fijo = rotativa("Turno III", 7, PlantillaEntity.Anclaje.DIA_SEMANA, 0);
        PlantillaTurnoEntity d = tipoDiurno();
        // Índice 0 = lunes; miércoles = índice 2.
        List<PlantillaDiaEntity> secuencia = patron(fijo, null, null, d, null, null, null, null);

        // Generar partiendo un JUEVES (2026-06-04).
        List<Candidato> turnos = RotativaEngine.expandir(
                List.of(new Asignacion(fijo, null, secuencia, funcionario(2, "Fijo"), puesto(1, "Urg 1"))),
                LocalDate.of(2026, 6, 4), 28, ESPECIAL);

        assertEquals(4, turnos.size());
        assertTrue(turnos.stream().allMatch(t -> t.fechaInicio().getDayOfWeek() == DayOfWeek.WEDNESDAY),
                "todos los turnos deben caer en miércoles");
        assertEquals(LocalDate.of(2026, 6, 10), turnos.get(0).fechaInicio());
    }

    // =====================================================================
    // Horas por tipo de día (RF5)
    // =====================================================================

    @Test
    @DisplayName("Diurno: hábil 08-20 (12 h); sábado/domingo/festivo 09-20 (11 h)")
    void horasDiurno() {
        PlantillaEntity diaria = rotativa("Diaria", 1, PlantillaEntity.Anclaje.FECHA_INICIO, 0);
        List<PlantillaDiaEntity> secuencia = patron(diaria, tipoDiurno());

        List<Candidato> turnos = RotativaEngine.expandir(
                List.of(new Asignacion(diaria, null, secuencia, null, puesto(1, "P"))),
                LUNES_1_JUNIO, 29, ESPECIAL);

        Candidato lunesHabil = turnos.get(0);                          // lun 1 jun
        Candidato sabado = turnos.get(5);                              // sáb 6 jun
        Candidato feriadoLunes = turnos.get(28);                       // lun 29 jun (festivo)

        assertEquals(LocalTime.of(8, 0), lunesHabil.horaInicio());
        assertEquals(12.0, lunesHabil.horas());

        assertEquals(LocalTime.of(9, 0), sabado.horaInicio(), "sábado parte 09:00");
        assertEquals(11.0, sabado.horas());

        assertEquals(LocalTime.of(9, 0), feriadoLunes.horaInicio(), "festivo parte 09:00 aunque sea lunes");
        assertEquals(11.0, feriadoLunes.horas());
    }

    @Test
    @DisplayName("Nocturno que amanece en sáb/dom/festivo termina 09:00 → turno de 13 h")
    void nocturnoQueAmaneceEnEspecialDura13Horas() {
        PlantillaEntity nocturna = rotativa("Nocturna", 1, PlantillaEntity.Anclaje.FECHA_INICIO, 0);
        List<PlantillaDiaEntity> secuencia = patron(nocturna, tipoNocturno());

        List<Candidato> turnos = RotativaEngine.expandir(
                List.of(new Asignacion(nocturna, null, secuencia, null, puesto(1, "P"))),
                LUNES_1_JUNIO, 29, ESPECIAL);

        Candidato lunesANoche = turnos.get(0);   // lun 1 → mar 2 (hábil): 20:00-08:00, 12 h
        Candidato viernesANoche = turnos.get(4); // vie 5 → sáb 6 (especial): 20:00-09:00, 13 h
        Candidato domingoANoche = turnos.get(6); // dom 7 → lun 8 (hábil)
        Candidato nocheAlFeriado = turnos.get(27); // dom 28 → lun 29 (festivo): 13 h

        assertEquals(12.0, lunesANoche.horas());
        assertEquals(LocalTime.of(8, 0), lunesANoche.horaFin());

        assertEquals(13.0, viernesANoche.horas(), "la noche previa al finde termina 1 h después");
        assertEquals(LocalTime.of(9, 0), viernesANoche.horaFin());

        assertEquals(LocalTime.of(20, 0), domingoANoche.horaInicio(),
                "el nocturno no usa horaInicioEspecial (no definida): parte 20:00 igual");
        assertEquals(12.0, domingoANoche.horas(), "amanece lunes hábil → termina 08:00");

        assertEquals(13.0, nocheAlFeriado.horas(), "amanece en festivo → termina 09:00");
    }

    // =====================================================================
    // Precedencia y absorción (RF3)
    // =====================================================================

    @Test
    @DisplayName("El volante (prioridad alta) absorbe el turno del fijo en el mismo puesto; el fijo queda para reubicar")
    void volanteAbsorbeAlFijoEnMismoPuesto() {
        PuestoEntity urgencia1 = puesto(1, "Urg 1");
        FuncionarioEntity volanteFunc = funcionario(1, "Volante");
        FuncionarioEntity fijoFunc = funcionario(2, "Fijo");

        // Volante: ciclo 6 anclado a fecha, prioridad 10, día+noche al inicio del ciclo.
        PlantillaEntity volante = rotativa("Volante", 6, PlantillaEntity.Anclaje.FECHA_INICIO, 10);
        List<PlantillaDiaEntity> secVolante = patron(volante, tipoDiurno(), tipoNocturno(), null, null, null, null);

        // Fijo: diurno todos los miércoles, prioridad 0.
        PlantillaEntity fijo = rotativa("Turno III", 7, PlantillaEntity.Anclaje.DIA_SEMANA, 0);
        List<PlantillaDiaEntity> secFijo = patron(fijo, null, null, tipoDiurno(), null, null, null, null);

        List<Candidato> candidatos = RotativaEngine.expandir(List.of(
                new Asignacion(volante, null, secVolante, volanteFunc, urgencia1),
                new Asignacion(fijo, null, secFijo, fijoFunc, urgencia1)
        ), LUNES_1_JUNIO, 42, ESPECIAL);

        Composicion res = RotativaEngine.componer(candidatos);

        // Días-D del volante: 1,7,13,19,25 jun, 1,7 jul. Miércoles del horizonte: 3,10,17,24 jun, 1,8 jul.
        // → único choque diurno: MIÉRCOLES 1 DE JULIO. (El nocturno del volante que termina un
        // miércoles 08:00 toca el borde del diurno 08:00 y NO cuenta como solape.)
        assertEquals(1, res.absorciones().size(), "exactamente un miércoles del horizonte choca con el volante");
        var absorcion = res.absorciones().get(0);
        assertEquals(LocalDate.of(2026, 7, 1), absorcion.perdedor().fechaInicio());
        assertEquals(fijoFunc.getIdFuncionario(), absorcion.perdedor().funcionario().getIdFuncionario());
        assertEquals(volanteFunc.getIdFuncionario(), absorcion.ganador().funcionario().getIdFuncionario());

        // El ganador sí está entre los materializados; el perdedor no.
        assertTrue(res.ganadores().contains(absorcion.ganador()));
        assertFalse(res.ganadores().contains(absorcion.perdedor()));

        // El fijo conserva 5 de sus 6 miércoles.
        long miercolesDelFijo = res.ganadores().stream()
                .filter(c -> c.plantilla() == fijo).count();
        assertEquals(5, miercolesDelFijo);
    }

    @Test
    @DisplayName("Sin absorción si los puestos son distintos o la prioridad es igual")
    void sinAbsorcionEntrePuestosDistintosOIgualPrioridad() {
        FuncionarioEntity a = funcionario(1, "A"), b = funcionario(2, "B");

        PlantillaEntity rotA = rotativa("A", 1, PlantillaEntity.Anclaje.FECHA_INICIO, 10);
        PlantillaEntity rotB = rotativa("B", 1, PlantillaEntity.Anclaje.FECHA_INICIO, 10); // misma prioridad

        List<Candidato> mismoDiaDistintoPuesto = RotativaEngine.expandir(List.of(
                new Asignacion(rotA, null, patron(rotA, tipoDiurno()), a, puesto(1, "P1")),
                new Asignacion(rotB, null, patron(rotB, tipoDiurno()), b, puesto(2, "P2"))
        ), LUNES_1_JUNIO, 1, ESPECIAL);

        Composicion res1 = RotativaEngine.componer(mismoDiaDistintoPuesto);
        assertEquals(2, res1.ganadores().size(), "puestos distintos conviven");
        assertTrue(res1.absorciones().isEmpty());

        List<Candidato> mismoPuestoIgualPrioridad = RotativaEngine.expandir(List.of(
                new Asignacion(rotA, null, patron(rotA, tipoDiurno()), a, puesto(1, "P1")),
                new Asignacion(rotB, null, patron(rotB, tipoDiurno()), b, puesto(1, "P1"))
        ), LUNES_1_JUNIO, 1, ESPECIAL);

        Composicion res2 = RotativaEngine.componer(mismoPuestoIgualPrioridad);
        assertEquals(2, res2.ganadores().size(), "igual prioridad no absorbe (lo resuelve la capa de persistencia)");
        assertTrue(res2.absorciones().isEmpty());
    }

    // =====================================================================
    // Posiciones con desfase (RF2)
    // =====================================================================

    @Test
    @DisplayName("Dos posiciones de la misma rotativa corren el patrón desfasado (equipo rotando)")
    void posicionesConDesfase() {
        PlantillaEntity volante = rotativa("Volante", 6, PlantillaEntity.Anclaje.FECHA_INICIO, 10);
        PlantillaTurnoEntity d = tipoDiurno(), n = tipoNocturno();
        List<PlantillaDiaEntity> secuencia = patron(volante, d, n, null, null, null, null);

        PlantillaPosicionEntity pos1 = new PlantillaPosicionEntity(volante, "Urgenciólogo 1", 1, 0);
        PlantillaPosicionEntity pos2 = new PlantillaPosicionEntity(volante, "Urgenciólogo 2", 2, 3);

        List<Candidato> turnos = RotativaEngine.expandir(List.of(
                new Asignacion(volante, pos1, secuencia, funcionario(1, "U1"), puesto(1, "P1")),
                new Asignacion(volante, pos2, secuencia, funcionario(2, "U2"), puesto(2, "P2"))
        ), LUNES_1_JUNIO, 6, ESPECIAL);

        // pos1 (desfase 0): día-D el 1 jun y noche el 2 jun.
        // pos2 (desfase 3): índice = (offset+3) mod 6 → índice 0 cae en offset 3 → día-D el 4 jun, noche el 5 jun.
        List<Candidato> deU2 = turnos.stream().filter(t -> t.funcionario().getIdFuncionario() == 2L).toList();
        assertEquals(2, deU2.size());
        assertEquals(Set.of(LocalDate.of(2026, 6, 4), LocalDate.of(2026, 6, 5)),
                Set.of(deU2.get(0).fechaInicio(), deU2.get(1).fechaInicio()),
                "con desfase 3, el par día/noche de la posición 2 cae el 4-5 de junio");
    }
}
