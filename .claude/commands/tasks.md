---
description: Fase 3 TASKS — descompone el plan en tareas atomicas y ordenadas (tasks.md).
---
Estas en la fase TASKS del pipeline SDD de DevMaker. El objetivo es convertir el plan tecnico en una lista de tareas ejecutables.

Tu trabajo es DELEGAR esta fase al subagente `task-planner` mediante la herramienta Task/Agent, no escribir las tareas tu mismo.

GATE SDD (verificar ANTES de delegar):
1. Identifica el `specs/NNN-slug/` activo (el mas reciente con artefactos). Debe existir `plan.md`. Si no existe, DETENTE y dile al usuario que primero ejecute `/plan`. No se descomponen tareas sin un plan aprobado.

Recupera contexto: invoca a `memory-keeper` (o lee `.engram/memory-index.md`) para traer lecciones sobre estimacion y secuenciacion de tareas anteriores.

Delega a `task-planner` con este encargo:
- Entrada: la ruta del `specs/NNN-slug/plan.md` activo (y su `spec.md` para trazabilidad) mas el contexto de `.engram`.
- Salida esperada: crear `specs/NNN-slug/tasks.md` partiendo de la plantilla `specs/000-template/tasks.md`.
- Las tareas deben ser: atomicas, ordenadas, testeables, con dependencias explicitas entre ellas y trazadas a los requisitos del spec. Cada tarea con un identificador y un estado (pendiente/en curso/hecha).

Al terminar, muestra la ruta del `tasks.md`, resume la cantidad de tareas y la primera tarea ejecutable con tono de mentor (en español, explicando el porque) e indica que el siguiente paso es `/implement`. Recuerda que IMPLEMENT no debe empezar hasta que las tareas esten aprobadas.
