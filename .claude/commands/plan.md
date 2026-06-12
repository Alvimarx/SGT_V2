---
description: Fase 2 PLAN — convierte la spec aprobada en un plan tecnico (plan.md).
---
Estas en la fase PLAN del pipeline SDD de DevMaker. El objetivo es transformar la especificacion en un plan de arquitectura y decisiones tecnicas.

Tu trabajo es DELEGAR esta fase al subagente `solution-architect` mediante la herramienta Task/Agent, no diseñar tu mismo.

GATE SDD (verificar ANTES de delegar):
1. Identifica la spec activa: la carpeta mas reciente bajo `specs/NNN-slug/` que tenga `spec.md`. Si no existe ninguna `spec.md`, DETENTE y dile al usuario que primero ejecute `/specify <idea>`. No se puede planificar sin spec.
2. Confirma que el `spec.md` esta completo (requisitos, user stories, criterios de aceptacion). Si esta incompleto, sugiere volver a `/specify` antes de avanzar.

Recupera contexto: invoca a `memory-keeper` (o lee `.engram/memory-index.md`) para traer decisiones de arquitectura previas y lecciones relevantes.

Delega a `solution-architect` con este encargo:
- Entrada: la ruta del `specs/NNN-slug/spec.md` activo y el contexto de `.engram`.
- Salida esperada: crear `specs/NNN-slug/plan.md` partiendo de la plantilla `specs/000-template/plan.md`.
- El plan debe incluir: arquitectura propuesta, decisiones tecnicas con su justificacion, modelo de datos, dependencias/integraciones y riesgos con mitigaciones.

Al terminar, muestra la ruta del `plan.md`, resume las decisiones clave con tono de mentor (en español, explicando el porque) e indica que el siguiente paso es `/tasks`. Recuerda que TASKS no debe empezar hasta que el plan este aprobado.
