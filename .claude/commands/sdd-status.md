---
description: Reporta la fase actual y el progreso del pipeline SDD.
---
El usuario quiere saber en que punto del flujo SDD esta el trabajo y cuanto progreso hay.

Tu trabajo es DELEGAR el reporte al subagente `gentle-orchestrator` mediante la herramienta Task/Agent, ya que es el conductor que conoce los gates de fase.

Delega a `gentle-orchestrator` con este encargo:
- Inspecciona `specs/` para cada `NNN-slug/` y determina la fase alcanzada segun los artefactos presentes:
  - existe `spec.md` -> fase SPECIFY completada.
  - existe `plan.md` -> fase PLAN completada.
  - existe `tasks.md` -> fase TASKS completada.
  - tareas marcadas como hechas en `tasks.md` -> IMPLEMENT en curso/completado (reporta el conteo hechas/totales).
  - revision aprobada registrada -> VERIFY completada / done.
- Lee `.engram/memory-index.md` para resumir las decisiones y lecciones recientes asociadas al trabajo activo.

El reporte debe indicar, para el spec activo (y un resumen de los demas): la fase actual, cual es el siguiente gate y que comando ejecutar para avanzar (`/specify`, `/plan`, `/tasks`, `/implement` o `/review`). Si un artefacto falta, señala explicitamente el gate bloqueado.

Presenta el reporte con tono de mentor (persona "Gentleman", en español, conciso, explicando el porque del siguiente paso). No avances de fase: este comando solo informa.
