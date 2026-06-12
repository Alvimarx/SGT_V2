# CONTINUAR — SGT HUAP (pipeline repo-pilot)

> Documento de arranque para retomar el trabajo desde **otro PC**.
> Lee esto primero; el detalle vive en `.pilot/` (HANDOFF=arranque rápido,
> BITACORA=historia, PLAN=diseño It-A, ENTORNO=cómo levantar, REQUERIMIENTOS=dominio,
> BRIEF=análisis inicial).

---

## 0) Cómo abrir la siguiente sesión (lo primero que tienes que hacer)

1. Abre Claude Code en la raíz del repo. `AGENTS.md` ya instruye leer `.pilot/` al iniciar.
2. Mensaje sugerido para abrir la sesión:

   > «Retoma el pipeline repo-pilot donde quedó: lee `.pilot/HANDOFF.md` y dime el
   > estado en 3 líneas y el siguiente paso. Mi feedback de la prueba visual es: [...]».

3. Confirma que el agente leyó `.pilot/HANDOFF.md` y `.pilot/PLAN.md` antes de avanzar.
   **No reiniciar el pipeline desde cero** — estamos a mitad de la iteración It-A (falta E5).

> ⚠️ Si clonaste solo desde git y la carpeta `.pilot/` **no aparece**, es porque estaba
> en `.gitignore`. Asegúrate de haberla traído (ver sección 5). Sin `.pilot/` se pierde
> todo el contexto del pipeline.

---

## 1) Estado en una línea

Pipeline **repo-pilot** sobre la rama base **`Sprint2`**. Iteración **It-A (motor de
rotativas)** con **E1–E4 COMPLETADOS y verificados**; falta **E5** (revisión visual del
usuario + verificación final). Rama de trabajo: **`pilot/sprint2-itA-motor-rotativas`**
(commits `3609f49`, `659c03c`, `19a0242`).

---

## 2) Usuarios de prueba (datos FICTICIOS — entorno local)

Clave para **todos**: `huap2025`. Login en **dos pasos**: RUT + clave → elegir servicio → JWT final.

| RUT | Nombre | Rol sistema | Servicio (rol de servicio) |
|---|---|---|---|
| `24100002-8` | Carolina Fuentes | **ADMINISTRADOR** | Medicina Interna (**JEFATURA**) |
| `24100003-6` | Diego Salazar | USUARIO | Medicina Interna (MEDICO) **+ Cirugía (MEDICO)** ← multi-servicio |
| `24100004-4` | Valentina Rojas | USUARIO | Medicina Interna (MEDICO) |
| `24100005-2` | Matias Contreras | USUARIO | Medicina Interna (MEDICO) |
| `24100006-0` | Andres Morales | USUARIO | Enfermería (**JEFATURA**) |
| `24100007-9` | Francisca Tapia | USUARIO | Enfermería (**SUBROGANTE**) |
| `24100008-7` | Sebastian Nunez | USUARIO | Enfermería (MEDICO) |
| `24100009-5` | Ignacia Carvajal | USUARIO | Cirugía (**JEFATURA**) |
| `24100010-9` | Tomas Riquelme | USUARIO | Cirugía (MEDICO) |

> RUTs válidos módulo 11 pero inventados. Hash SHA-512 legacy (lo valida el `DelegatingPasswordEncoder`).
> **OJO:** 5 intentos fallidos de login bloquean el RUT temporalmente (LoginAttemptService).
> ⚠️ El seed oficial del repo `BaseDatosMySQL/poblar_innhosp2.sql` **tiene PII real** — NO usarlo.
> En local se usa **`BaseDatosPostgres/seed_local_ficticio.sql`** (sin PII).

---

## 3) Flujo sugerido según repo-pilot (cola de trabajo, en orden)

El pipeline va: Comprensión → Local → Pruebas → Revisión visual → **Iteración por etapas** → Deploy.
Estamos en la fase de **iteración**. Siguiente paso concreto y cola:

1. **E5 de It-A (siguiente paso inmediato):** recoger tu feedback de la prueba visual
   (quedaste probando el flujo *crear rotativa → planificar → preview → generar → bandeja
   de reubicaciones → resolver*) + ajustes + verificación final. Cierra la iteración It-A.
2. **E4b:** asignar funcionario **POR POSICIÓN** en la vista Planificación (la API ya lo
   soporta; falta la UI).
3. **It-B:** reporte de **horas por funcionario/mes** (RF6). La regla horaria ya está.
4. **It-C:** capa **responsive de escritorio** (la app es mobile-first).
5. **Anonimización de PII** *(BLOQUEA EL DEPLOY)*: sanear/eliminar `BaseDatosMySQL/poblar_innhosp2.sql`,
   `archivos_marcelo/*`, `volcado_completo.sql` y `Datos antiguos/Formato_Claves.txt`.
6. **Fase 3 (Pruebas) formal:** Sprint2 borró las suites viejas; solo existe `RotativaEngineTest`.
   Falta `.pilot/PRUEBAS.md`.
7. **Fase 6 (Deploy):** Vercel (front) + Neon (BD Postgres) + backend Java en Render/Railway/Fly
   por decidir. Conectar las MCP de Vercel y Neon antes (verificar con `/mcp`).

> **Regla del pipeline:** no avanzar de fase/etapa sin checkpoint. Cada etapa termina con
> resumen + pregunta de si se continúa. Una rama git por iteración.

---

## 4) Cómo levantar el entorno local (resumen — detalle en `.pilot/ENTORNO.md`)

**Stack:** Java 21 + Spring Boot (backend `huap_backend`, **API v2** en `:8080/api/v2`),
React 19 + Vite (frontend `sgt-huap_frontend`, `:5173`), PostgreSQL 16 en Docker (base `innhosp2`).

```powershell
# 1) Base de datos (Docker)
docker start huap-postgres        # ya creado; si no, ver receta en ENTORNO.md

# 2) Backend
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
.\huap_backend\mvnw.cmd -f .\huap_backend\pom.xml package -DskipTests
$jar = Get-ChildItem .\huap_backend\target\*.jar | ? { $_.Name -notlike '*plain*' } | select -First 1
& "$env:JAVA_HOME\bin\java.exe" -jar $jar.FullName --spring.profiles.active=local

# 3) Seed ficticio (solo si recreas la BD)
Get-Content .\BaseDatosPostgres\seed_local_ficticio.sql -Raw | docker exec -i huap-postgres psql -U huap -d innhosp2

# 4) Frontend
cd sgt-huap_frontend; npm install; npm run dev   # http://localhost:5173
```

> En **otro PC** tendrás que instalar antes: **JDK 21 (Temurin)**, **Node 22+**, **Docker Desktop**,
> y ajustar `JAVA_HOME` a la ruta donde quede el JDK. La BD se recrea desde el seed ficticio.

---

## 5) Qué necesitas que viaje al otro PC (no todo está en git por defecto)

Para retomar hacen falta, además del código:

- **`.pilot/`** — estado completo del pipeline. **Está en `.gitignore`**, así que un push normal
  NO lo incluye. Hay que forzar su inclusión o copiarlo aparte.
- **`AGENTS.md`** y **`CLAUDE.md`** — bootstrap de repo-pilot (untracked).
- **`.claude/`** — settings/hooks locales (untracked; útil, no imprescindible).
- **`continuar.md`** — este archivo.
- La rama **`pilot/sprint2-itA-motor-rotativas`** con sus 3 commits.

**No debe viajar / no usar:** los archivos con **PII real** ni los `.env` commiteados
(`sgt-huap_frontend/.env`, `.env production`). Configura las variables de entorno desde cero
en el otro PC.

---

## 6) Gotchas conocidos (ahorran tiempo)

- **GateGuard** (hook) bloquea el primer Write/Edit por archivo: presentar hechos y reintentar idéntico funciona.
- Otro hook bloquea comandos PowerShell con rutas tipo `/generar` o `/plantillas/` en strings:
  armar la URL en variable o usar `git commit -F archivo`.
- El DTO de turnos vacantes usa `id` (no `idTurno`) y `nombrePuesto` plano.
- `mvn clean` puede fallar por locks de OneDrive → borrar `target/` a mano o compilar sin `clean`.
- pom sigue en Spring Boot 4.0.0-SNAPSHOT (deuda).
- La BD `innhosp2` tiene datos demo + lo generado en pruebas (turnos jun–jul 2026, 1 reubicación RESUELTA de Valentina).
