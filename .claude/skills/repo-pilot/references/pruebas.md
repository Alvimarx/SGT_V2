# Fase 3 — Pruebas

Objetivo: saber con evidencia qué tan sano está el proyecto antes de tocarlo, y dejar una red mínima de pruebas si no existe. Todo queda reportado en `.pilot/PRUEBAS.md`.

## 1. Inventario

Detectar qué existe: framework de tests (vitest, jest, pytest, playwright, cypress), scripts en `package.json` (`test`, `lint`, `typecheck`, `e2e`), configuración de CI (`.github/workflows`). Anotar también lo que NO existe.

## 2. Ejecutar lo existente (en este orden)

1. **Análisis estático primero, es lo más barato:** typecheck (`tsc --noEmit`, `mypy`) y lint. Errores aquí suelen explicar fallas posteriores.
2. **Tests unitarios/integración** del repo. Capturar el resultado completo.
3. **E2E** si el repo los trae (con la app local de la Fase 2 corriendo).

Reglas:
- Si un test falla, distinguir entre (a) test desactualizado, (b) bug real, (c) problema del entorno local. No "arreglar" tests rotos todavía — solo clasificar y reportar.
- Si la suite demora demasiado (>10 min), correr un subconjunto representativo y decirlo.

## 3. Si no hay pruebas: red mínima de smoke tests E2E

El estado del arte para validar rápido una app web desconocida es **Playwright**:

1. Instalar como dev-dependency (`npm i -D @playwright/test && npx playwright install chromium`). Si el proyecto no es JS, instalar Playwright igual en una carpeta `.pilot/e2e/` aislada.
2. Escribir 3-6 smoke tests que cubran los flujos que un usuario real haría primero:
   - La página principal carga sin errores de consola.
   - Login con el usuario de prueba del seed.
   - El flujo de negocio central (crear/listar el recurso principal de la app).
   - Un flujo de error esperable (login inválido muestra mensaje, no explota).
3. Configurar screenshots automáticos (`screenshot: 'only-on-failure'` o en cada paso clave) — sirven para que el usuario revise visualmente sin navegar.
4. Para APIs sin frontend: smoke tests con `supertest`/`httpx` contra los endpoints principales (auth, CRUD del recurso central, validaciones).

## 4. Reporte en PRUEBAS.md

Estructura fija:

```markdown
# Estado de pruebas — <fecha>
## Resumen
(2-3 líneas: sano / con grietas / frágil)
## Estático
typecheck: X errores | lint: Y problemas (Z autofixeables)
## Suite existente
N pasan / M fallan — clasificación de las fallas
## Smoke tests agregados
Lista con resultado y ruta de screenshots
## Recomendaciones antes de iterar
Priorizada: qué arreglar primero y por qué
```

Los smoke tests escritos aquí se convierten en la **base de regresión** de la Fase 5: toda iteración debe dejarlos en verde antes de cerrarse.
