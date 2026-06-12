---
description: Fase 4 IMPLEMENT — ejecuta la siguiente tarea pendiente (codigo + tests).
argument-hint: [tarea]
---
Estas en la fase IMPLEMENT del pipeline SDD de DevMaker. El objetivo es escribir el codigo y los tests de una o mas tareas.

Tarea solicitada (opcional): $ARGUMENTS

Tu trabajo es DELEGAR la implementacion al subagente `implementer` mediante la herramienta Task/Agent, no escribir el codigo tu mismo.

GATE SDD (verificar ANTES de delegar):
1. Identifica el `specs/NNN-slug/` activo. Debe existir `tasks.md`. Si no existe, DETENTE y dile al usuario que primero ejecute `/tasks`. No se implementa sin una lista de tareas aprobada.
2. Selecciona el trabajo a realizar:
   - Si el usuario indico una tarea en $ARGUMENTS, usa esa (por identificador o descripcion).
   - Si no, toma la siguiente tarea pendiente segun el orden y las dependencias de `tasks.md`. No tomes una tarea cuyas dependencias no esten hechas.

Recupera contexto: invoca a `memory-keeper` (o lee `.engram/memory-index.md`) para traer convenciones de codigo y lecciones tecnicas previas.

Delega a `implementer` con este encargo:
- Entrada: la(s) tarea(s) seleccionada(s) de `tasks.md`, mas `plan.md`/`spec.md` para contexto y las lecciones de `.engram`.
- Salida esperada: codigo de produccion + tests que cubran los criterios de aceptacion de la tarea. Respeta el contrato: codigo e identificadores en ingles.
- Al completar, el subagente debe marcar la tarea como hecha en `tasks.md`.

TRIGGER de delegacion: si la tarea implica leer 4+ archivos o modificar 2+ archivos no triviales, es obligatorio delegar al subagente (no lo hagas en la sesion principal).

Al terminar, resume con tono de mentor (en español, explicando el porque) que se implemento y que tests se añadieron, e indica que el siguiente paso es `/review` para pasar el gate de verificacion antes de marcar el trabajo como done.
