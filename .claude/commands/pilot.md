---
description: Ejecuta el pipeline repo-pilot sobre el repositorio actual (comprensión → local → pruebas → iteración → deploy)
argument-hint: [descripción inicial del proyecto y/o objetivo]
---

Usa el skill `repo-pilot` sobre este repositorio.

Contexto entregado por el usuario: $ARGUMENTS

Instrucciones:
1. Si existe `.pilot/`, lee `BITACORA.md` y `PLAN.md`, resume en 3 líneas dónde quedó el trabajo y propone el siguiente paso.
2. Si no existe, inicia en la Fase 0: confirma con el usuario la descripción del proyecto y hasta qué fase quiere llegar (¿solo entender? ¿local? ¿hasta Vercel/Neon?).
3. Respeta todos los checkpoints del skill: nunca avances de fase sin confirmación del usuario.
