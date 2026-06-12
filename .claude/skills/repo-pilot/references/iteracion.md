# Fase 5 — Iteración de cambios por etapas

Ciclo disciplinado para cada cambio o conjunto de cambios. Nunca saltar directo a escribir código: el costo de explorar y planificar es mínimo comparado con rehacer una implementación mal enfocada. Si el usuario tiene instalado el plugin Superpowers, usar sus skills equivalentes (brainstorming, writing-plans, TDD, subagent-driven-development) en lugar de duplicar; este documento es el fallback autocontenido.

## Etapa A — Exploración de la problemática

Entrada: lo que el usuario reportó en la Fase 4 o pidió directamente.

1. Hacer preguntas hasta entender el problema real, no el síntoma. Una pregunta por turno, partiendo por las que más acotan. Proponer interpretaciones ("¿te refieres a X o a Y?") en vez de preguntas abiertas cuando sea posible.
2. Explorar el código afectado: ¿dónde vive hoy esa lógica? ¿qué la toca? ¿hay deuda relacionada anotada en BITACORA.md?
3. Proponer 2-3 enfoques con sus trade-offs y recomendar uno. Esperar elección del usuario.

## Etapa B — Requerimientos

Escribir/actualizar `.pilot/REQUERIMIENTOS.md` para esta iteración:

```markdown
# Iteración <N>: <título corto>
## Problemática
(El problema en palabras del usuario + lo descubierto en la exploración)
## Requerimientos
R-01: ... (funcional, verificable)
R-02: ...
## Fuera de alcance
(Explícito: qué NO se hará en esta iteración)
## Criterios de aceptación
Por requerimiento: cómo se sabrá que está cumplido (idealmente, un test)
```

**Checkpoint:** el usuario aprueba los requerimientos antes de planificar.

## Etapa C — Plan

Escribir `.pilot/PLAN.md` con etapas pequeñas y verificables:

- Cada etapa: qué archivos se tocan, qué test la valida, cómo revertirla.
- Orden: primero lo que desbloquea (esquema/migraciones), luego backend, luego frontend, al final pulido.
- Marcar las etapas con ☐ y actualizarlas a ☑ al completarlas — esto es lo que permite retomar si la sesión se corta.

**Checkpoint:** el usuario aprueba el plan. Recién aquí se crea la rama: `git checkout -b iteracion-<N>-<slug>`.

## Etapa D — Ejecución con TDD

Por cada etapa del plan:

1. **Rojo:** escribir el test que valida el criterio de aceptación. Correrlo y verlo fallar (si pasa sin código nuevo, el test está malo o el requerimiento ya estaba cumplido).
2. **Verde:** implementar lo mínimo que lo hace pasar.
3. **Refactor:** limpiar sin cambiar comportamiento, con los tests en verde.
4. Commit por etapa con mensaje convencional (`feat:`, `fix:`, `refactor:`) referenciando el requerimiento (`R-01`).
5. Actualizar PLAN.md (☑) y BITACORA.md con cualquier decisión no trivial.

Reglas durante la ejecución:
- Si aparece algo fuera del plan (bug nuevo, refactor tentador), anotarlo en BITACORA.md y seguir. Solo desviarse si bloquea la etapa actual, y avisando.
- Si una etapa resulta mucho más grande de lo planificado, parar y replanificar con el usuario en vez de improvisar.

## Etapa E — Verificación y cierre

1. Correr la suite completa: estático + unitarios + smoke tests de regresión (Fase 3). Todo en verde es condición de cierre.
2. Verificación manual guiada: dar al usuario los pasos exactos para probar visualmente cada requerimiento en local.
3. Revisar el diff completo de la rama (`git diff main...HEAD`) buscando: código muerto, secretos, console.logs, cambios fuera de alcance.
4. Con el visto bueno del usuario: merge a main (o PR si el repo tiene flujo de PRs). Cerrar la iteración en BITACORA.md.

El ciclo vuelve a la Etapa A para la siguiente iteración, o avanza a la Fase 6 (deploy) cuando el usuario lo decida.
