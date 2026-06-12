---
description: Guarda una decision o leccion en la memoria persistente (.engram).
argument-hint: [nota]
---
El usuario quiere persistir conocimiento en la memoria del proyecto (estilo engram: What / Why / Where / Learned).

Nota a recordar: $ARGUMENTS

Tu trabajo es DELEGAR el guardado al subagente `memory-keeper` mediante la herramienta Task/Agent.

Antes de delegar:
1. Si la nota esta vacia, pide al usuario que indique que quiere recordar.

Delega a `memory-keeper` con este encargo:
- Entrada: la nota "$ARGUMENTS".
- Clasifica la nota y guardala en el subdirectorio adecuado de `.engram`:
  - `.engram/decisions/` para decisiones tecnicas o de producto.
  - `.engram/lessons/` para lecciones aprendidas y errores a evitar.
  - `.engram/projects/` para contexto especifico de un proyecto/spec.
- Estructura la entrada en formato engram: What (que se decidio/aprendio), Why (por que), Where (donde aplica: spec/archivo/fase) y Learned (insight). Incluye la fecha.
- Actualiza `.engram/memory-index.md` añadiendo una linea que apunte a la nueva entrada, para que `/recall` la encuentre.

Al terminar, confirma con tono de mentor (en español, conciso) que se guardo, en que categoria y por que esa clasificacion ayuda a futuras sesiones.
