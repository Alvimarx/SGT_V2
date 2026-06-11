package com.pingeso.HUAP.Service;

import com.pingeso.HUAP.Entity.FuncionarioEntity;
import com.pingeso.HUAP.Entity.PlantillaDiaEntity;
import com.pingeso.HUAP.Entity.PlantillaEntity;
import com.pingeso.HUAP.Entity.PlantillaPosicionEntity;
import com.pingeso.HUAP.Entity.PlantillaTurnoEntity;
import com.pingeso.HUAP.Entity.PuestoEntity;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Motor PURO de expansión y composición de rotativas (RF1-RF4). Sin Spring ni I/O:
 * recibe los datos y un predicado de "día especial" (sáb/dom/festivo) y produce
 * turnos candidatos. La persistencia vive en PlanificacionService.
 *
 * Conceptos (definiciones del dominio, ver .pilot/REQUERIMIENTOS.md):
 * - El patrón de una rotativa cubre un ciclo de N DÍAS (cicloDias). Con anclaje
 *   DIA_SEMANA el índice 0 del patrón es LUNES (ciclos múltiplo de 7, estilo
 *   histórico); con anclaje FECHA_INICIO el índice 0 es la fecha de inicio de la
 *   generación y el ciclo corre fijo cruzando semanas y meses (ej. volante cada 6 días).
 * - Cada posición de la rotativa corre el mismo patrón desplazado desfaseDias.
 * - Horario por tipo de día: inicio según el tipo de día de la fecha de inicio,
 *   término según el tipo de día de la fecha de término (diurno festivo 11 h,
 *   nocturno que amanece en festivo 13 h).
 * - Composición por precedencia: si dos candidatos del MISMO puesto se solapan y
 *   tienen distinta prioridad, gana la mayor y el perdedor queda absorbido (su
 *   funcionario debe reubicarse; RF3).
 */
public final class RotativaEngine {

    private RotativaEngine() {
    }

    // =====================================================================
    // Modelo de entrada/salida
    // =====================================================================

    /** Una línea de planificación a expandir: rotativa (+posición opcional) cubierta por un funcionario en un puesto. */
    public record Asignacion(
            PlantillaEntity plantilla,
            PlantillaPosicionEntity posicion,      // null = rotativa completa (legacy, desfase 0)
            List<PlantillaDiaEntity> secuencia,    // patrón ordenado por diaIndex (0..ciclo-1)
            FuncionarioEntity funcionario,         // null = generar vacante
            PuestoEntity puesto                    // null = sin puesto
    ) {
    }

    /** Turno candidato ya materializado en fechas/horas concretas (aún no persistido). */
    public record Candidato(
            LocalDate fechaInicio,
            LocalDate fechaFin,
            LocalTime horaInicio,
            LocalTime horaFin,
            PlantillaEntity plantilla,
            PlantillaPosicionEntity posicion,
            FuncionarioEntity funcionario,
            PuestoEntity puesto,
            PlantillaTurnoEntity tipo,
            int prioridad
    ) {

        public LocalDateTime inicio() {
            return fechaInicio.atTime(horaInicio);
        }

        public LocalDateTime fin() {
            return fechaFin.atTime(horaFin);
        }

        /** Duración real en horas (ej. 12.0, 11.0, 13.0). */
        public double horas() {
            return Duration.between(inicio(), fin()).toMinutes() / 60.0;
        }

        /** Solape de intervalos [inicio, fin) — tocarse en el borde no cuenta. */
        public boolean solapaCon(Candidato otro) {
            return inicio().isBefore(otro.fin()) && otro.inicio().isBefore(fin());
        }
    }

    /** Un candidato de menor prioridad absorbido por uno de mayor prioridad (mismo puesto, horario solapado). */
    public record Absorcion(Candidato ganador, Candidato perdedor) {
    }

    /** Resultado de componer: turnos a materializar + absorciones para reubicar. */
    public record Composicion(List<Candidato> ganadores, List<Absorcion> absorciones) {
    }

    // =====================================================================
    // Horizonte (RF4)
    // =====================================================================

    /** Mínimo común múltiplo de los ciclos: el horizonte en que todas las rotativas "dan la vuelta". */
    public static int lcm(Collection<Integer> ciclos) {
        int resultado = 1;
        for (Integer c : ciclos) {
            if (c == null || c <= 0) continue;
            resultado = lcm(resultado, c);
        }
        return resultado;
    }

    private static int lcm(int a, int b) {
        return Math.toIntExact((long) a / mcd(a, b) * b);
    }

    private static int mcd(int a, int b) {
        while (b != 0) {
            int t = b;
            b = a % b;
            a = t;
        }
        return a;
    }

    // =====================================================================
    // Expansión (RF1 + RF2 + RF5)
    // =====================================================================

    /**
     * Expande todas las asignaciones sobre [fechaInicio, fechaInicio + horizonteDias)
     * resolviendo el horario real de cada fecha con el predicado de día especial.
     */
    public static List<Candidato> expandir(
            List<Asignacion> asignaciones,
            LocalDate fechaInicio,
            int horizonteDias,
            Predicate<LocalDate> esDiaEspecial
    ) {
        List<Candidato> candidatos = new ArrayList<>();

        for (Asignacion asignacion : asignaciones) {
            PlantillaEntity plantilla = asignacion.plantilla();
            if (plantilla == null || plantilla.isEliminado()) continue;

            int ciclo = plantilla.getCicloDiasEfectivo();
            if (ciclo <= 0) continue;

            int desfase = asignacion.posicion() != null ? asignacion.posicion().getDesfaseDias() : 0;

            // Patrón indexado: diaIndex -> tipos de turno del día. Un mismo día del ciclo
            // puede tener VARIOS bloques (ej. volante: día + noche seguidos el mismo día).
            Map<Integer, List<PlantillaTurnoEntity>> patron = new HashMap<>();
            for (PlantillaDiaEntity dia : asignacion.secuencia()) {
                if (dia.getPlantillaTurno() == null) continue; // día libre
                patron.computeIfAbsent(dia.getDiaIndex(), k -> new ArrayList<>())
                        .add(dia.getPlantillaTurno());
            }

            // Con anclaje DIA_SEMANA el índice 0 del patrón es lunes: se corrige por
            // el día de la semana de la fecha de inicio (lunes=0 ... domingo=6), así
            // la generación puede partir cualquier día sin desalinear el patrón.
            int correccionSemana = plantilla.getAnclajeEfectivo() == PlantillaEntity.Anclaje.DIA_SEMANA
                    ? fechaInicio.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue()
                    : 0;

            for (int offset = 0; offset < horizonteDias; offset++) {
                int indice = Math.floorMod(offset + correccionSemana + desfase, ciclo);

                List<PlantillaTurnoEntity> tiposDelDia = patron.get(indice);
                if (tiposDelDia == null) continue; // día libre

                LocalDate fechaDia = fechaInicio.plusDays(offset);

                for (PlantillaTurnoEntity tipo : tiposDelDia) {
                    if (tipo.isEliminado()) continue;

                    // Nocturno/24h: si el término base no es posterior al inicio base, cruza medianoche.
                    boolean cruzaMedianoche = !tipo.getHoraTermino().isAfter(tipo.getHoraInicio());
                    LocalDate fechaFin = cruzaMedianoche ? fechaDia.plusDays(1) : fechaDia;

                    LocalTime hi = tipo.resolverHoraInicio(esDiaEspecial.test(fechaDia));
                    LocalTime hf = tipo.resolverHoraFin(esDiaEspecial.test(fechaFin));

                    candidatos.add(new Candidato(
                            fechaDia, fechaFin, hi, hf,
                            plantilla,
                            asignacion.posicion(),
                            asignacion.funcionario(),
                            asignacion.puesto(),
                            tipo,
                            plantilla.getPrioridadEfectiva()
                    ));
                }
            }
        }

        return candidatos;
    }

    // =====================================================================
    // Composición por precedencia (RF3)
    // =====================================================================

    /**
     * Resuelve conflictos entre candidatos del MISMO puesto con horarios solapados:
     * gana el de mayor prioridad; el perdedor queda absorbido (no se materializa,
     * pero se devuelve para crear su reubicación). Con igual prioridad ambos se
     * conservan (el control de doble-asignación del funcionario lo hace la capa
     * de persistencia, que deja el turno vacante como hasta ahora).
     */
    public static Composicion componer(List<Candidato> candidatos) {
        List<Candidato> ganadores = new ArrayList<>();
        List<Absorcion> absorciones = new ArrayList<>();

        // Agrupar por puesto: la absorción es "el volante pasa por TU puesto".
        Map<Object, List<Candidato>> porPuesto = new HashMap<>();
        for (Candidato c : candidatos) {
            Object clave = c.puesto() != null ? c.puesto().getIdPuesto() : "SIN_PUESTO";
            porPuesto.computeIfAbsent(clave, k -> new ArrayList<>()).add(c);
        }

        for (List<Candidato> grupo : porPuesto.values()) {
            // Mayor prioridad primero; así los perdedores se comparan contra ganadores ya aceptados.
            grupo.sort((a, b) -> Integer.compare(b.prioridad(), a.prioridad()));

            List<Candidato> aceptadosDelGrupo = new ArrayList<>();
            for (Candidato c : grupo) {
                Candidato absorbidoPor = null;
                for (Candidato aceptado : aceptadosDelGrupo) {
                    if (aceptado.prioridad() > c.prioridad() && aceptado.solapaCon(c)) {
                        absorbidoPor = aceptado;
                        break;
                    }
                }
                if (absorbidoPor != null) {
                    absorciones.add(new Absorcion(absorbidoPor, c));
                } else {
                    aceptadosDelGrupo.add(c);
                }
            }
            ganadores.addAll(aceptadosDelGrupo);
        }

        // Orden estable por fecha/hora (y puesto) para la persistencia y la previsualización.
        ganadores.sort(
                Comparator.comparing(Candidato::inicio)
                        .thenComparing(c -> c.puesto() != null ? c.puesto().getIdPuesto() : null,
                                Comparator.nullsFirst(Comparator.naturalOrder()))
        );

        return new Composicion(ganadores, absorciones);
    }
}
