# Fase 6 — Deploy a Vercel + Neon Postgres

Objetivo: el proyecto corriendo en el Vercel del usuario con su base de datos en Neon, esquema migrado (y datos migrados si corresponde), todo documentado en `.pilot/DEPLOY.md`.

Regla de oro: **preview primero, producción solo con aprobación explícita en ese turno.** Toda operación destructiva sobre Neon (drop, reset, sobreescritura de datos) se muestra como SQL/comando antes de ejecutarse.

## 1. Pre-vuelo

- Confirmar que el usuario tiene CLI autenticadas: `vercel whoami` y `neonctl me` (o que prefiere hacer los pasos de dashboard él mismo — en ese caso, darle instrucciones exactas y pedir los valores resultantes, como la connection string).
- Verificar que el proyecto buildea local en modo producción (`npm run build`). Arreglar errores de build antes de tocar Vercel.
- Revisar compatibilidad con Vercel: si el backend es un servidor de larga vida (Express puro, FastAPI con websockets, workers), evaluar si cabe en serverless/funciones de Vercel o si hay que adaptar (por ejemplo, Express → handler, o avisar que esa parte necesita otro hosting). No forzar silenciosamente una arquitectura que no calza: explicarlo y proponer opciones.

## 2. Base de datos en Neon

1. Crear proyecto/base en Neon (`neonctl projects create` o dashboard) o usar una existente que el usuario indique. Convención: branch `main` = producción, branch `dev`/`preview` = pruebas.
2. Obtener connection strings **pooled** (para la app, vía pgbouncer) y **directa** (para migraciones). Con Prisma: `DATABASE_URL` = pooled, `DIRECT_URL` = directa.
3. Verificar conectividad con un `SELECT 1` antes de migrar.

## 3. Migración de esquema

- **Prisma:** `prisma migrate deploy` contra la branch de preview primero. Si el repo nunca usó migraciones (solo `db push`), generar la migración inicial (`prisma migrate diff` → baseline) en vez de pushear a ciegas.
- **Drizzle:** `drizzle-kit migrate`. **SQL crudo:** aplicar archivos en orden con psql, dentro de una transacción cuando sea posible.
- Si la base de Neon ya tiene datos (proyecto preexistente), **nunca** correr migraciones sin antes: (a) comparar esquema actual vs. esperado, (b) hacer respaldo (`pg_dump`) o branch de Neon como snapshot — los branches de Neon son copy-on-write, es el respaldo más barato.

## 4. Migración de datos (solo si el usuario la pide)

Casos típicos: traer datos desde otra base (Heroku, Supabase, un Postgres on-premise) o promover datos de una branch a otra.

1. Respaldo del origen y del destino primero.
2. Método estándar: `pg_dump --no-owner --no-privileges` del origen → `pg_restore`/`psql` al destino. Para tablas con conflicto, acordar estrategia con el usuario (truncar y cargar vs. upsert).
3. Validar post-migración: conteo de filas por tabla origen vs. destino, y 2-3 consultas de negocio (el registro más reciente, un join clave).
4. **Jamás** sembrar datos ficticios en la base de producción. El seed es solo para local/preview.

## 5. Vercel

1. `vercel link` en la raíz del repo (crear el proyecto si no existe).
2. Variables de entorno por ambiente con `vercel env add`: `DATABASE_URL`/`DIRECT_URL` de Neon, secretos regenerados para producción (no reutilizar los de `.env.local`), y el resto de variables detectadas en la Fase 2. Llevar checklist: toda variable de `.env.local` debe tener decisión explícita (misma / nueva / no aplica en prod).
3. Configurar build si hace falta (`vercel.json`: framework, comando de build, funciones). Si las migraciones deben correr en deploy, preferir correrlas manualmente antes del deploy en vez de en el build de Vercel (los builds no deberían mutar la base).
4. **Deploy de preview:** `vercel` (sin `--prod`). Probar contra la branch `dev` de Neon.

## 6. Verificación de preview

Correr los smoke tests E2E de la Fase 3 apuntando a la URL de preview (`BASE_URL=https://...vercel.app`). Verificar además: login, escritura real a la base de Neon (crear un registro y verlo), y logs de funciones en Vercel sin errores.

**Checkpoint:** entregar la URL de preview al usuario para revisión visual.

## 7. Producción

Solo tras aprobación explícita:
1. Migrar esquema en la branch `main` de Neon (con snapshot previo).
2. Apuntar variables de producción de Vercel a esa branch.
3. `vercel --prod`.
4. Smoke test mínimo en la URL de producción y revisión de logs.

## 8. DEPLOY.md

Documentar: URLs (preview y prod), proyecto/branches de Neon, dónde están las variables, comando exacto para migrar en el futuro, procedimiento de rollback (redeploy de versión anterior en Vercel + restore de branch en Neon), y pendientes.
