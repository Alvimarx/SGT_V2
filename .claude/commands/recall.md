---
description: Busca decisiones y lecciones en la memoria persistente (.engram).
argument-hint: [query]
---
El usuario quiere recuperar conocimiento previo desde la memoria del proyecto.

Consulta: $ARGUMENTS

Tu trabajo es DELEGAR la busqueda al subagente `memory-keeper` mediante la herramienta Task/Agent.

Antes de delegar:
1. Si la consulta esta vacia, pide al usuario que indique sobre que tema quiere recordar (o ofrece listar las entradas mas recientes del indice).

Delega a `memory-keeper` con este encargo:
- Entrada: la consulta "$ARGUMENTS".
- Empieza por `.engram/memory-index.md` para localizar entradas relevantes y luego abre las notas correspondientes en `.engram/decisions/`, `.engram/lessons/` y `.engram/projects/`.
- Devuelve las coincidencias mas relevantes mostrando: que dice (What), por que (Why), donde aplica (Where) y el insight (Learned), citando la ruta del archivo de cada hallazgo.

Al terminar, sintetiza los resultados con tono de mentor (en español, conciso, explicando el porque son relevantes para lo que el usuario esta haciendo ahora). Si no hay coincidencias, dilo claramente y sugiere usar `/remember` para empezar a construir esa memoria.
