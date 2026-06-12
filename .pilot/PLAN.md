# PLAN — It-A: Motor de rotativas (posiciones, precedencia, ciclo en días)

> Fase 5b del pipeline. Base: rama `Sprint2` (rama de trabajo `pilot/sprint2-itA-motor-rotativas`).
> Requisitos: `.pilot/REQUERIMIENTOS.md` (RF1-RF4 + regla horaria RF5 a nivel de esquema).
> Estado: ☐ pendiente de aprobación del usuario.

## Diseño

### D1. Modelo de datos (evolución, no reemplazo)

1. **`plantilla` (rotativa)**
   - `semanas: Byte` → **`ciclo_dias: int`** (migración: ciclo_dias = semanas×7).
   - Nuevo `anclaje: enum {DIA_SEMANA, FECHA_INICIO}` — DIA_SEMANA: ciclo múltiplo de 7, dia_index 0 = lunes (comportamiento actual); FECHA_INICIO: ciclo libre (ej. volante = 6), dia_index 0 = fecha de inicio de la generación.
   - Nuevo `prioridad: int` (mayor gana; volante > fijos).
2. **`plantilla_posicion` (NUEVA)**: `id, id_plantilla, nombre ("urgenciólogo 1", "primer ayudante"...), orden, desfase_dias (int, default 0)`. Todas las posiciones comparten el patrón de la rotativa, corrido `desfase_dias`. Migración: 1 posición default por plantilla existente.
3. **`planificacion_asignacion`**: `id_plantilla` → **`id_plantilla_posicion`** (+ funcionario?, puesto? igual que hoy). Migración: apuntar a la posición default.
4. **`plantilla_turno` (tipo de turno)**: `hora_inicio/hora_termino` → **`hora_inicio_habil, hora_fin_habil, hora_inicio_especial, hora_fin_especial`** (especial = sáb/dom/festivo). Resolución al materializar: inicio según tipo-de-día de la fecha de inicio; fin según tipo-de-día de la fecha de término. Cubre: diurno festivo 09-20 (11 h), **nocturno previo a festivo 20-09 (13 h)**, 24 h con continuidad. Migración: hábil = valores actuales; especial = {inicio: 09:00 si inicio era 08:00±30min, si no igual; fin: 09:00 si fin era 08:00±30min, si no igual}. Reemplaza el parche `ajustarHoraInicioParaFinDeSemanaOFeriado`.
5. **`reubicacion` (NUEVA)**: `id, id_turno_ganador (FK turnos), id_funcionario_desplazado, id_plantilla_posicion_origen, fecha_original, estado {PENDIENTE, RESUELTA, DESCARTADA}, id_turno_resolucion (FK turnos, nullable), nota`. Trazabilidad de absorciones por precedencia.
6. Composición de patrones complejos (caso Urgencia): **no** se agrega DSL; el funcionario se asigna a 2+ rotativas (base semanal + capa "fines de semana cada 6 semanas" con su propio ciclo y prioridad). El motor compone.

### D2. Motor de generación (`GestionTurnoService` v2 + `RotativaEngine` nuevo, puro y testeable)

Entrada: planificación + fecha_inicio + horizonte (default = **LCM(ciclo_dias de las rotativas involucradas)**; ej. 6 y 7 → 42 días).
1. Expandir cada asignación (posición+funcionario) sobre el horizonte según anclaje y desfase → turnos candidatos `(fecha, tipo_turno, posición, funcionario, puesto, prioridad)`.
2. Resolver horario real por fecha (regla hábil/especial + HolidayService).
3. Componer: agrupar candidatos por `(puesto, solapamiento temporal)`; gana mayor `prioridad`; perdedores → registros `reubicacion` PENDIENTE (no se pierden horas silenciosamente).
4. Persistir idempotente (preview JSON con `?preview=true` antes de escribir; delete-range existente para regenerar).

### D3. API (`/api/v2`)

- CRUD plantilla: + `ciclo_dias, anclaje, prioridad`; subrecurso `/posiciones`.
- `POST /planificaciones/{id}/generar?fechaInicio=&horizonteDias=&preview=true|false`.
- `GET /reubicaciones?servicioId=&estado=` · `PUT /reubicaciones/{id}/resolver` (asignar turno alternativo, ej. domingo anterior/sábado siguiente) · `PUT /reubicaciones/{id}/descartar`.

### D4. Frontend (mínimo It-A; pulido y desktop en It-C)

- Creador de rotativa: ciclo en días + anclaje + prioridad + lista de posiciones (nombre, desfase).
- Planificación: asignar funcionario por **posición**; botón Generar con **previsualización** (calendario del ciclo completo) antes de confirmar.
- Bandeja "Reubicaciones pendientes" para jefatura (resolver/descartar).

### D5. Fuera de alcance It-A
Reportes de horas (It-B) · responsive PC (It-C) · motor automático de reglas de reubicación (se resuelve manual-asistido; automatización futura) · anonimización PII (transversal, antes del deploy).

## Etapas (cada una con commit propio; TDD en E2)

- ☑ **E1 — Esquema + migración** (2026-06-11): PlantillaEntity +ciclo_dias/anclaje/prioridad (semanas se mantiene por compat); PlantillaTurnoEntity +hora_inicio_especial/hora_fin_especial con resolvers; PlantillaPosicionEntity y ReubicacionEntity nuevas (+repos); PlanificacionAsignacion +FK posición opcional. Backfill aplicado en innhosp2; seed actualizado con volante (par día+noche el MISMO día, hallado en datos reales de la UI) y Turno III.
- ☑ **E2 — RotativaEngine (TDD)** (2026-06-11): 9/9 tests verdes (LCM, volante 6d cruzando mes, par mismo-día, fijo miércoles partiendo en jueves, horas 12/11/13, absorción única con trazabilidad, sin-absorción entre puestos distintos/igual prioridad, desfase posiciones). Integrado en PlanificacionService (generarTurnos v2: horizonte LCM por defecto, preview, reubicaciones; ya no exige lunes). Smoke E2E real: preview 42 días/19 turnos/1 absorción; nocturno 13 h del 15-jul detectó el feriado real 16-jul (Virgen del Carmen); generación persistió 19 turnos + 1 reubicación PENDIENTE de Valentina. Fix de motor descubierto en datos reales: múltiples bloques por día del ciclo.
- ☑ **E3 — API** (2026-06-11, commit 19a0242): ReubicacionController (GET/resolver/descartar con validación de vacante+choques), CRUD de posiciones como subrecurso de plantillas, PlantillaDTO/Service con cicloDias/anclaje/prioridad (valida múltiplo de 7 solo en anclaje semanal), asignaciones con idPlantillaPosicion, SecurityConfig con reubicaciones en service-admin. Smoke por rol: MEDICO bloqueado.
- ☑ **E4 — UI mínima** (2026-06-11, commit 19a0242): editor de rotativas con tipo de patrón (semanal/ciclo libre), prioridad y posiciones con desfase; DayGrid en modo "Día 1..N"; modal de generación con previsualización REAL del motor (LCM, horas, absorciones); bandeja Reubicaciones para jefatura (resolver con vacantes ordenadas por cercanía / descartar) cableada en Prop4. `npm run build` verde. **Pendiente E4b**: asignar funcionario POR POSICIÓN en la vista Planificación (la API ya lo soporta; la UI sigue asignando por rotativa).
- ☐ **E5 — Verificación**: suite completa + smoke E2E del flujo desde la UI (crear rotativa volante → planificar → preview → generar → bandeja → resolver) + revisión visual del usuario + actualización de ENTORNO.

## Riesgos

- Migración de `planificacion_asignacion` y `plantilla_turno` toca datos existentes → script reversible + respaldo (local: dump previo).
- El módulo Planificación del front (Sprint2) asume 1 funcionario por plantilla → ajustar sus llamadas (riesgo de regresión en vistas existentes; cubrir con smoke).
- `semanas` se usa en UI actual → mantener computado `semanas = ceil(ciclo_dias/7)` en DTO para compatibilidad visual mientras se migra la UI.
