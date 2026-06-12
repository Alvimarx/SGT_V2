# REQUERIMIENTOS — Iteración "Motor de rotativas, horas y responsive PC"

> Fase 5a del pipeline repo-pilot, sobre rama `Sprint2`. Fuente: feedback de dominio del usuario
> (2026-06-11, ver BITACORA Fase 4). Estado: **borrador — pendiente de respuestas a preguntas abiertas**.

## 1. Glosario del dominio (definiciones del usuario)

- **Turno**: bloque de tiempo que debe ser cubierto (turnos de 12 h, de 24 h). Existe independiente de quién lo cubra.
- **Rotativa**: la regla con que se distribuyen los equipos para cubrir los turnos. Es un patrón que se repite.
  - Ej. *turno volante*: hace dos turnos seguidos (día y noche) **cada 6 días** → ciclo de 6 días, NO alineado a la semana.
  - Ej. *turno III*: trabaja **todos los miércoles** del mes, **excepto cuando el volante pasa por él** → patrón semanal CON regla de precedencia (el volante lo absorbe/anula).
- **Posición**: cada rotativa tiene un número determinado de posiciones que se cubren simultáneamente:
  "primer ayudante", "urgenciólogo 1", "urgenciólogo 2", "médico general 1", "sala 1/sala 2", "sala hombres/sala mujeres".
  (El sistema actual modela solo "puestos" del servicio, mezclando lugar físico con posición funcional de la rotativa.)
- **Ciclo completo**: el horizonte en que TODAS las rotativas del servicio "dan toda la vuelta" y el patrón global vuelve a repetirse (mínimo común múltiplo de los ciclos individuales; ej. volante 6 días + semanal 7 días → 42 días).
- **Regla horaria por calendario**: el mismo turno parte **08:00-20:00 de lunes a viernes** y **09:00-20:00 los sábados, domingos y festivos**. Los festivos son ocasionales → un calendario generado NO puede "clonarse hacia abajo": cada materialización debe consultar el calendario de feriados (API Boostr ya integrada). Esto además cambia el total de horas (12 h vs 11 h) y es relevante para el conteo.

## 2. Brechas del modelo actual (Sprint2) vs el dominio

| # | Brecha | Evidencia en código |
|---|---|---|
| B1 | Los ciclos de rotativa están forzados a **semanas completas** y anclados al día de la semana (`semanas`×7 con `dia_index`). El volante "cada 6 días" no es representable. | `PlantillaEntity.semanas` (Byte), `PlantillaDiaEntity.diaIndex` |
| B2 | **No existe precedencia/override entre rotativas** ("turno III excepto cuando pasa el volante"). Cada plantilla se genera aislada; superponer dos rotativas sobre el mismo turno produce duplicados o conflictos sin regla de resolución. (La v1 tenía prioridad de "pintado" en el front; la v2 relacional la perdió.) | `GestionTurnoService` genera por plantilla individual; no hay campo prioridad |
| B3 | **No hay posiciones por rotativa**: `planificacion_asignacion` es 1 plantilla → 1 funcionario → 1 puesto. No se puede declarar "esta rotativa tiene 3 posiciones" ni asignar un equipo con desfases (urgenciólogo 1 y 2 siguen el mismo patrón corrido). | `PlanificacionAsignacionEntity` |
| B4 | `puestos` mezcla lugar físico con posición funcional; las posiciones deberían pertenecer a la rotativa (o al menos distinguirse). | `PuestoEntity` plano por servicio |
| B5 | `plantilla_turno` tiene **horas fijas** (`hora_inicio`/`hora_termino`). El ajuste finde/feriado existe pero como parche al guardar (08→09 si está entre 07:30-08:30). El "tipo de turno" no declara la regla (semana vs finde/festivo) y el conteo de horas debe calcularse desde los turnos materializados, no desde el patrón. | `PlantillaTurnoEntity`; `TurnoService.ajustarHoraInicioParaFinDeSemanaOFeriado:96`; `GestionTurnoService:139` |
| B6 | **Conteo de horas por funcionario**: requerido (planillas/contratos); hay endpoints de stats pero su exactitud con horas variables y nocturnos que cruzan medianoche está por validar (Fase 3). | `TurnoController /servicio/{id}/funcionarios-stats` |
| B7 | Frontend **hecho para celular**; falta capa responsive de escritorio (PC) para las vistas principales. | sgt-huap_frontend (Sprint2) |

## 3. Requerimientos funcionales (borrador)

**RF1 — Rotativas con ciclo en días.** Una rotativa define su patrón sobre un ciclo de N **días** (no semanas). Patrones alineados a semana siguen siendo posibles (N múltiplo de 7 + anclaje a día de semana); patrones tipo volante usan ciclo libre (ej. 6) anclado a una **fecha de inicio**.

**RF2 — Posiciones por rotativa.** Una rotativa declara sus posiciones (1..N, con nombre: "urgenciólogo 1", "primer ayudante", "sala 2"…). La generación produce un turno por posición×bloque del patrón. La asignación de personas es por posición (equipo), permitiendo desfase de ciclo por posición (la posición 2 corre el mismo patrón desplazado K días).

**RF3 — Precedencia entre rotativas.** Al componer las rotativas de un servicio sobre el mismo horizonte, una rotativa de mayor prioridad **absorbe** el turno de la de menor prioridad cuando coinciden (regla volante > turno III). El resultado materializado no duplica turnos: deja constancia de qué rotativa cedió (para trazabilidad/conteo).

**RF4 — Horizonte de generación = ciclo completo.** El sistema calcula el ciclo completo (LCM de los ciclos de las rotativas seleccionadas) y permite generar/previsualizar ese horizonte y repetirlo hacia adelante, **rematerializando** contra el calendario de feriados real de cada fecha (nunca clonado ciego).

**RF5 — Regla horaria por tipo de día.** Un tipo de turno declara horarios por regla: `hábil: 08:00-20:00`, `sáb/dom/festivo: 09:00-20:00` (extensible). La materialización resuelve el horario según la fecha (festivos via HolidayService). El parche actual de ±1 h al guardar se reemplaza por esta regla explícita.

**RF6 — Conteo de horas.** Reporte por funcionario y período (mes): horas programadas vs efectivas según turnos materializados (considerando horas reales por fecha, nocturnos que cruzan medianoche, y turnos absorbidos por precedencia). Exportable.

**RF7 — Capa responsive de escritorio.** Las vistas principales (agenda/calendario, planificación, solicitudes, administración) usables en pantalla de PC (breakpoints ≥1024 px), manteniendo la experiencia móvil actual.

## 4. Preguntas abiertas — RESPONDIDAS por el usuario (2026-06-11)

1. **Regla horaria exacta** ✅: el 09:00 aplica al inicio del bloque **diurno** en sáb/dom/festivo. ADEMÁS, la **noche previa termina 1 h después** (09:00 en vez de 08:00) → ese nocturno es de **13 h**. Regla general adoptada: *hora de inicio se resuelve según el tipo de día de la FECHA DE INICIO; hora de término según el tipo de día de la FECHA DE TÉRMINO* (diurno: 08→09 inicio; nocturno: 08→09 término; cubre también 24 h y mantiene continuidad de cobertura).
2. **Volante** ✅: es solo UN ejemplo — el sistema debe soportar **muchos patrones de 12 h**. Casos reales adicionales: (a) volante = día+noche seguidos cada 6 días; (b) si un fijo de martes es absorbido por el volante, **se reubica** al domingo de la semana anterior y al sábado de la semana siguiente; (c) en Urgencia: base semanal lunes-día + martes-noche, MÁS cada 6 semanas un fin de semana de obligaciones (viernes-noche + domingo-día; otro fin de semana sábado-día + domingo-noche). → Conclusión de diseño: los patrones complejos se modelan por **composición de rotativas** (base semanal + capa de baja frecuencia), no con un único molde.
3. **Precedencia** ✅: el desplazado **se reubica/compensa** — la absorción genera una reubicación que debe resolverse (no se pierden las horas sin más).
4. **Posiciones**: sin respuesta explícita → **supuesto It-A**: posiciones fijas durante el ciclo; patrones distintos = rotativas distintas (revisar en checkpoint de verificación).
5. **Alcance**: el motor nuevo **evoluciona** el módulo Planificación existente (migración de datos: `semanas`→`ciclo_dias`, posición default por plantilla), no un modo paralelo.

## 4b. Decisión de priorización ✅
**It-A primero** (motor de rotativas), luego It-B (horas), luego It-C (responsive PC).

## 5. Propuesta de slicing (a confirmar en el checkpoint)

- **It-A (modelo + motor)**: RF1-RF4 — remodelar rotativa/posición/precedencia + generador con preview. Es el corazón; TDD sobre el generador (casos volante/turno III/feriados).
- **It-B (horas)**: RF5-RF6 — regla horaria declarativa + reporte de horas.
- **It-C (responsive PC)**: RF7.
- Pre-requisito transversal ya acordado: anonimización de PII antes de cualquier deploy (independiente de esta iteración).
