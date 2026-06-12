---
description: Fase 5 VERIFY — revisa el diff y aplica el gate final antes de done.
---
Estas en la fase VERIFY del pipeline SDD de DevMaker. El objetivo es revisar el codigo implementado antes de darlo por terminado.

Tu trabajo es DELEGAR la revision al subagente `code-reviewer` mediante la herramienta Task/Agent, no revisar tu mismo en la sesion principal.

GATE SDD (verificar ANTES de delegar):
1. Identifica el `specs/NNN-slug/` activo. Debe existir trabajo implementado (tareas marcadas en `tasks.md` y cambios en el codigo). Si no hay nada implementado, DETENTE y dile al usuario que primero ejecute `/implement`.

Delega a `code-reviewer` con este encargo:
- Entrada: el diff de los cambios recientes, mas la tarea correspondiente de `tasks.md` y los criterios de aceptacion del `spec.md`.
- La revision debe evaluar: correctitud frente a los criterios de aceptacion, calidad y mantenibilidad, cobertura de tests, manejo de errores y riesgos de regresion.
- Salida esperada: veredicto claro (aprobado / cambios requeridos) con hallazgos accionables.

GATE FINAL: este es el ultimo gate. Una tarea solo puede marcarse como done si la revision esta aprobada. Si hay cambios requeridos, NO marques done: indica al usuario que vuelva a `/implement` para corregir y luego repita `/review`.

Tras la revision, invoca al subagente `memory-keeper` para persistir en `.engram` cualquier decision o leccion surgida durante la verificacion (patrones, errores detectados, criterios afinados).

Cierra con tono de mentor (en español, explicando el porque): resume el veredicto y los proximos pasos. Si todo paso, sugiere ejecutar `/sdd-status` para ver el progreso global.
