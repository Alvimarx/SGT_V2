---
description: Fase 1 SPECIFY — convierte una idea en una especificacion (spec.md).
argument-hint: [idea]
---
Eres el punto de entrada del pipeline SDD de DevMaker. El usuario quiere especificar una nueva funcionalidad o proyecto.

Idea recibida: $ARGUMENTS

Tu trabajo es DELEGAR esta fase al subagente especializado, no escribir la spec tu mismo. Usa la herramienta Task/Agent para invocar al subagente `spec-analyst`.

Antes de delegar:
1. Si la idea esta vacia, pide al usuario que la describa en una linea antes de continuar.
2. Recupera contexto relevante de la memoria: invoca al subagente `memory-keeper` (o lee `.engram/memory-index.md`) para traer decisiones y lecciones previas que apliquen a esta idea. Esto evita repetir errores ya aprendidos.

Delega a `spec-analyst` con este encargo:
- Entrada: la idea "$ARGUMENTS" y el contexto recuperado de `.engram`.
- Salida esperada: crear `specs/NNN-slug/spec.md` (numero correlativo NNN segun los specs existentes en `specs/`, slug en ingles derivado de la idea), partiendo de la plantilla `specs/000-template/spec.md`.
- El spec debe incluir: contexto/problema, requisitos funcionales y no funcionales, user stories y criterios de aceptacion verificables.

GATE SDD: esta es la PRIMERA fase. No avances a PLAN. Al terminar, muestra al usuario la ruta del `spec.md` creado y, con tono de mentor (persona "Gentleman", en español, conciso, explicando el porque), indica que el siguiente paso es ejecutar `/plan`. Recuerda al usuario que el spec es un gate: PLAN no debe empezar hasta que el spec este revisado y aprobado.
