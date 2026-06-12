# Fase 2 — Despliegue local con datos ficticios

Objetivo: la aplicación corriendo en el computador del usuario, con base de datos local y datos generados verosímiles, documentado en `.pilot/ENTORNO.md` de modo que `git clone` + 3 comandos basten para repetirlo.

## 1. Detección del stack

Buscar en este orden y registrar lo encontrado:

| Señal | Implica |
|---|---|
| `docker-compose.yml` / `compose.yaml` | Respetar el compose del proyecto; es el camino preferido |
| `prisma/schema.prisma` | Prisma: usar `prisma migrate dev` + seed |
| `drizzle.config.*` | Drizzle: `drizzle-kit push/migrate` |
| carpeta `migrations/` con .sql | Migraciones crudas: aplicar con psql en orden |
| `alembic.ini` | Python/Alembic: `alembic upgrade head` |
| `next.config.*` / `vite.config.*` | Frontend Next/Vite |
| `pyproject.toml` / `requirements.txt` | Backend Python (FastAPI/Django/Flask) |
| `vercel.json` | Pistas de cómo espera desplegarse |

## 2. Base de datos local

Preferencia: **Postgres en Docker** (aislado, descartable):

```bash
docker run -d --name pilot-pg-<proyecto> -e POSTGRES_PASSWORD=pilot -e POSTGRES_DB=<proyecto> -p 5432:5432 postgres:16
```

- Si el puerto 5432 está ocupado, usar 5433+ y documentarlo.
- Si el usuario no tiene Docker o prefiere otra cosa, alternativas: Postgres local ya instalado, o un **branch de desarrollo en Neon** (gratis, no toca producción). Nunca apuntar el entorno local a la base de producción.
- Para SQLite (si el proyecto lo usa), no hay nada que levantar.

## 3. Variables de entorno

1. Partir de `.env.example` si existe; si no, inferir las variables leyendo el código (`process.env.*`, `os.environ`, config de Prisma).
2. Crear `.env.local` (o `.env` según lo que el framework lea) con valores locales: `DATABASE_URL` apuntando al Postgres de Docker, secretos generados (`openssl rand -hex 32`), URLs de servicios externos en modo mock o sandbox.
3. Para integraciones externas sin sandbox (pasarelas de pago, APIs de terceros con credenciales reales): dejar la variable con un placeholder, anotar en `ENTORNO.md` qué funcionalidad queda inhabilitada y, si es central para probar, proponer un mock.

## 4. Esquema y seed de datos ficticios

1. Aplicar el esquema con la herramienta del proyecto (migrate dev / push / sql).
2. Si el repo ya trae seed (`prisma/seed.ts`, `seeds/`, fixtures), usarlo primero.
3. Si no trae, **escribir un script de seed** (`.pilot/seed.ts` o `.pilot/seed.py`) con datos generados:
   - Usar `@faker-js/faker` (JS) o `faker` (Python), con locale acorde al dominio (`es` / `es_CL` cuando el proyecto sea chileno).
   - Volumen razonable: suficiente para que listados, paginación y búsquedas se vean reales (~20-200 filas por tabla principal), no millones.
   - Respetar las reglas del dominio: claves foráneas coherentes, fechas plausibles, estados distribuidos (no todo "activo"). Si hay RUT chileno, generarlo con dígito verificador válido (módulo 11). Si hay datos clínicos, que sean 100% ficticios y plausibles, jamás copiados de datos reales.
   - Crear siempre 1-2 usuarios de prueba con credenciales conocidas y documentadas (ej. `admin@test.local` / `Pilot1234!`), uno por rol relevante.
4. El seed debe ser **idempotente o reseteable**: documentar el comando para borrar y volver a sembrar.

## 5. Levantar y verificar

1. Instalar dependencias (`npm ci`/`pnpm i`/`pip install -e .` según lockfile).
2. Levantar en modo dev. Si hay frontend y backend separados, levantar ambos (puertos distintos) y verificar que el frontend apunte al backend local.
3. Verificación mínima antes de avisar al usuario:
   - El proceso arranca sin errores fatales en consola.
   - `curl` al health endpoint o a la ruta raíz responde 200.
   - Login con el usuario de prueba funciona (vía API si es posible).
4. Si algo falla, arreglar lo mínimo para levantar (dependencias rotas, versiones de Node) y anotar cada parche en `BITACORA.md` — son candidatos a commit en la Fase 5.

## 6. Documentar en ENTORNO.md

Incluir: comandos exactos para levantar desde cero, puertos, credenciales de prueba, comando de re-seed, qué quedó mockeado/inhabilitado, y problemas conocidos.
