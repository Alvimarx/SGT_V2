# ENTORNO LOCAL — SGT HUAP **Sprint2** (Fase 2, sobre PostgreSQL)

> Montaje de evaluación en Windows sobre la rama **`Sprint2`** (repo Diego9028), **directo en Postgres**.
> Backend y frontend nativos; sólo la BD va en Docker. Rama de trabajo: `pilot/sprint2-local-postgres`.
> ⚠ Reemplaza al montaje anterior hecho sobre `main` (obsoleto; la BD `innhosp` v1 fue eliminada).

## URLs y puertos

| Servicio | URL | Puerto |
|---|---|---|
| **Frontend (Vite dev)** | http://localhost:5173 | 5173 |
| Backend (Spring Boot, **API v2**) | http://localhost:8080/api/v2 | 8080 |
| PostgreSQL (Docker `huap-postgres`) | localhost:5432, base **`innhosp2`** | 5432 |

## Credenciales de prueba (datos FICTICIOS)

Clave para **todos**: `huap2025`. Login en **dos pasos**: RUT+clave → elegir servicio → JWT final.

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

> RUTs válidos módulo 11, inventados. Hash SHA-512 legacy (el `DelegatingPasswordEncoder` BCrypt+fallback lo valida).
> Hay 15 turnos demo de junio 2026 (asignados y libres) + plantillas de rotación por servicio.
> **OJO:** 5 intentos fallidos de login bloquean el RUT temporalmente (LoginAttemptService).

## Cómo levantar todo

### 1) PostgreSQL (Docker) — contenedor ya creado
```powershell
docker start huap-postgres     # (creación inicial documentada abajo)
# Primera vez:
# docker run -d --name huap-postgres -e POSTGRES_USER=huap -e POSTGRES_PASSWORD=huap_local_dev `
#   -e POSTGRES_DB=innhosp2 -p 5432:5432 -v huap-pgdata:/var/lib/postgresql/data postgres:16
# (si el contenedor ya existía con otra DB: docker exec huap-postgres psql -U huap -d postgres -c "CREATE DATABASE innhosp2 OWNER huap;")
```

### 2) Backend (Hibernate crea el esquema v2)
```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
.\huap_backend\mvnw.cmd -f .\huap_backend\pom.xml package -DskipTests
$jar = Get-ChildItem .\huap_backend\target\*.jar | ? { $_.Name -notlike '*plain*' } | select -First 1
& "$env:JAVA_HOME\bin\java.exe" -jar $jar.FullName --spring.profiles.active=local
```
Perfil en `huap_backend/src/main/resources/application-local.properties` → `jdbc:postgresql://localhost:5432/innhosp2`.

### 3) Seed ficticio (tras el primer arranque del backend)
```powershell
Get-Content .\BaseDatosPostgres\seed_local_ficticio.sql -Raw | docker exec -i huap-postgres psql -U huap -d innhosp2
```

### 4) Frontend
```powershell
cd sgt-huap_frontend; npm install; npm run dev   # http://localhost:5173 (.env ya apunta a /api/v2)
```

## Cambios hechos para el montaje (mínimos, uncommitted en la rama pilot)

1. `huap_backend/pom.xml`: + driver `org.postgresql:postgresql` (runtime).
2. `huap_backend/src/main/resources/application-local.properties`: perfil `local` → Postgres `innhosp2`.
3. `BaseDatosPostgres/seed_local_ficticio.sql`: seed ficticio v2 (espejo de `poblar_innhosp2.sql` sin PII real).
4. `.gitignore` raíz (de la fase anterior).

## Verificado (smoke, 2026-06-11)

- Backend Sprint2 arranca contra Postgres 16.14; **18 tablas v2** creadas por Hibernate.
- Login 2 pasos OK: preAuthToken → select-service → JWT final con `rol`, `rolSistema`, `servicioId`.
- Multi-servicio OK (Diego recibe 2 opciones).
- Endpoint protegido `GET /api/v2/turnos/servicio/1` → 10 turnos con token; 401 sin token; 401 credenciales malas.
- Vite 7.3.3 sirve la app; preflight CORS origin 5173 → 200 con Allow-Origin correcto.

## Notas

- El seed oficial del repo (`BaseDatosMySQL/poblar_innhosp2.sql`) **contiene PII real** (médicos del HUAP con RUT) — NO usarlo en local; la iteración de anonimización sigue pendiente (Fase 5).
- `docker-compose.dev.yml` (nuevo en Sprint2) levanta MySQL+backend+seeder+frontend autocontenido — útil como referencia, no usado aquí (montamos sobre Postgres).
- `setup_personal_aux.sql` (infraestructura "personalAux" de dev) no se cargó; evaluar en Fase 3/5 si algún flujo lo requiere.
