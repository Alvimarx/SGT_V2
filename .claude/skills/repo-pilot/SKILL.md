---
name: repo-pilot
description: Pipeline completo para adoptar un repositorio de GitHub clonado, comprenderlo, desplegarlo localmente con datos ficticios, probarlo, iterar cambios por etapas (exploración → requerimientos → plan → ejecución → pruebas) y desplegarlo en Vercel + Neon Postgres con migración de base de datos si es necesario. Usar este skill siempre que el usuario clone o mencione un repo nuevo y pida entenderlo, levantarlo local, hacerle cambios, probarlo o desplegarlo — aunque solo pida una de esas fases. También se activa con frases como "levanta este proyecto", "despliega esto en mi vercel", "haz que funcione local", "itera estos cambios" o "ejecuta el pipeline".
---

# Repo Pilot

Pipeline para tomar un repositorio ajeno (o propio abandonado) y llevarlo desde "recién clonado" hasta "desplegado en producción con cambios propios", de forma ordenada y con puntos de control donde el usuario revisa antes de continuar.

## Principios

1. **Nunca avanzar de fase sin checkpoint.** Cada fase termina con un resumen corto y la pregunta explícita de si se continúa. El usuario quiere probar visualmente entre medio — no le quites ese control.
2. **Todo el estado vive en `.pilot/`.** Si la sesión se corta, otra instancia de Claude Code debe poder retomar leyendo esa carpeta. Crear `.pilot/` en la raíz del repo y agregarla a `.gitignore` (salvo que el usuario quiera versionarla).
3. **No adivinar credenciales ni destruir datos.** Cualquier operación contra Vercel o Neon de producción requiere confirmación explícita. Las migraciones destructivas (DROP, ALTER que pierde datos) se muestran antes de ejecutarse.
4. **Datos ficticios verosímiles, nunca datos reales.** El seed local usa datos generados (faker o similar) coherentes con el dominio del proyecto. Si el dominio es chileno (RUT, direcciones, salud), generar datos con formato chileno válido pero ficticio.

## Estructura de estado

```
.pilot/
├── BRIEF.md          # Fase 1: qué es el proyecto, stack, arquitectura
├── ENTORNO.md        # Fase 2: cómo se levanta local, puertos, credenciales locales
├── PRUEBAS.md        # Fase 3: qué pruebas existen, cuáles se agregaron, resultados
├── REQUERIMIENTOS.md # Fase 5a: problemática y requerimientos de la iteración actual
├── PLAN.md           # Fase 5b: plan de ejecución por etapas con estado (☐/☑)
├── BITACORA.md       # Registro cronológico de decisiones y cambios
└── DEPLOY.md         # Fase 6: URLs, variables, estado de migraciones
```

Al iniciar cualquier sesión, leer primero `.pilot/` si existe para saber en qué fase quedó el trabajo.

## Fases

### Fase 0 — Arranque
Pedir (o extraer del mensaje del usuario):
- La descripción inicial del proyecto que él tenga (puede ser una frase).
- Qué quiere lograr al final: ¿solo entenderlo? ¿solo local? ¿hasta producción?
- Si hay cambios en mente, una descripción aproximada.

Crear `.pilot/` y registrar esto en `BITACORA.md`. Usar el TodoList para anotar todas las fases acordadas.

### Fase 1 — Comprensión
Objetivo: producir `BRIEF.md` que cualquier desarrollador podría leer para entender el proyecto en 5 minutos.

1. Leer README, package.json/pyproject/requirements, estructura de carpetas (2 niveles), archivos de configuración (docker-compose, vercel.json, prisma/schema, migraciones, .env.example).
2. Identificar: stack, arquitectura (monolito/monorepo/micro), base de datos y ORM, framework de frontend, autenticación, integraciones externas, scripts disponibles.
3. Contrastar con la descripción inicial del usuario: si el código contradice lo que él cree que es el proyecto, decirlo explícitamente.
4. Escribir `BRIEF.md` con: propósito, stack, mapa de carpetas comentado, modelo de datos resumido, puntos de entrada, deudas/riesgos visibles (dependencias muertas, secretos hardcodeados, falta de tests).

**Checkpoint:** mostrar resumen del BRIEF y preguntar si el entendimiento es correcto antes de levantar nada.

### Fase 2 — Despliegue local con datos ficticios
Leer `references/despliegue-local.md` para el procedimiento detallado por stack. Resultado: la app corriendo local con un seed de datos verosímiles y `ENTORNO.md` documentando cómo repetirlo.

**Checkpoint:** entregar la URL local y una lista de 3-5 cosas concretas que el usuario puede probar visualmente (usuarios de prueba, flujos clave). Esperar su visto bueno.

### Fase 3 — Pruebas
Leer `references/pruebas.md`. Resultado: suite ejecutada (la existente más smoke tests E2E si no hay nada), reporte en `PRUEBAS.md`.

**Checkpoint:** resumen de qué pasa, qué falla y qué se recomienda arreglar antes de iterar cambios.

### Fase 4 — Revisión visual del usuario
Fase pasiva: el usuario navega la app local. Ofrecer ayuda para reproducir flujos, crear datos extra o levantar herramientas (Prisma Studio, pgAdmin). Anotar en `BITACORA.md` todo lo que él reporte como problema o idea — eso alimenta la Fase 5.

### Fase 5 — Iteración de cambios por etapas
Leer `references/iteracion.md`. Es el ciclo estilo Superpowers: **exploración de la problemática → requerimientos → plan → ejecución con TDD → verificación**. Cada iteración va en su propia rama git. Repetir el ciclo tantas veces como el usuario quiera; la Fase 4 y 5 se alternan naturalmente.

### Fase 6 — Deploy a Vercel + Neon
Leer `references/deploy-vercel-neon.md`. Incluye: preparación del proyecto para Vercel, creación/conexión de la base en Neon, migración del esquema (y de datos si el usuario lo pide), variables de entorno, deploy de preview primero y producción después de aprobación explícita.

**Checkpoint final:** entregar URLs de preview y producción, y `DEPLOY.md` con todo documentado.

## Cómo retomar a mitad de camino

Si el usuario dice algo como "sigamos con el repo X" o "continúa donde quedamos":
1. Leer `.pilot/BITACORA.md` y `PLAN.md`.
2. Resumir en 3 líneas dónde quedó el trabajo.
3. Proponer el siguiente paso concreto y esperar confirmación.

## Qué NO hacer

- No ejecutar `vercel --prod`, `prisma migrate deploy` contra Neon, ni borrar branches de Neon sin confirmación explícita en ese mismo turno.
- No commitear archivos `.env` ni credenciales.
- No "arreglar" cosas fuera del alcance de la iteración actual: anotarlas en `BITACORA.md` como deuda y seguir.
- No saltarse los checkpoints aunque el camino parezca obvio.
