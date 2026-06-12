# Bitácora — Sistema de Gestión de Turnos HUAP

## 2026-06-11 — Fase 0: Arranque

**Descripción inicial del usuario:**
Sistema para gestionar turnos médicos, bastante avanzado, recibido para evaluación general. Es responsive a celular.

**Objetivo final acordado:**
1. Entenderlo (funcionalidades y reglas de negocio)
2. Montarlo local y evaluarlo
3. Optimizarlo
4. Migrar la base de datos a **Postgres** (backend y front pueden mantenerse — lo más sencillo)
5. Re-desplegarlo (destino según AGENTS.md: Vercel + Neon)

**Stack detectado en primer vistazo (Fase 0):**
- Backend: Java 21 + Spring Boot 3 + JPA/Hibernate (`huap_backend`, paquete `com.pingeso.HUAP`)
- Frontend: React 19 + Vite 7 + TailwindCSS (`sgt-huap_frontend`)
- BD: MySQL 8 (`BaseDatosMySQL/` con scripts SQL, BD `innhosp`)
- Infra: docker-compose con 3 backends + 3 frontends + Apache LB (hay también nginx.conf e INFORME que habla de nginx — posible inconsistencia)

**Alertas tempranas anotadas (a confirmar en Fase 1):**
- `sgt-huap_frontend/.env` y `.env production` están commiteados en el repo.
- Credenciales en claro en `docker-compose.yml` (DB root/secret, JWT_SECRET).
- Vercel no hospeda backends Java/Spring Boot — la Fase 6 requerirá decidir destino del backend (Render/Railway/Fly/etc.) o reescritura. Pendiente para checkpoint de Fase 1.
- INFORME_PROYECTO.md (dic 2025) describe nginx LB; docker-compose.yml actual usa Apache LB en puerto 5173. El informe puede estar desactualizado.

**Decisión:** se inicia Fase 1 — Comprensión, con exploración paralela (backend, frontend, BD, infra, riesgos).

## 2026-06-11 — Fase 1: Comprensión COMPLETADA

- Exploración paralela ejecutada (workflow de 5 agentes, ~254 lecturas). Síntesis en `.pilot/BRIEF.md`.
- **Hallazgo crítico transversal:** PII real de funcionarios del HUAP versionada (poblados SQL, volcado_completo.sql, archivos_marcelo/) + algoritmo de claves en Formato_Claves.txt → permite derivar credenciales reales. Bloquea cualquier deploy/publicación sin sanitizar.
- Hallazgos clave: generación de turnos vive en el frontend (PlantillaEngine.js); sin validación de solapamientos/horas máx/descansos; autorización backend insuficiente (sin @PreAuthorize); SHA-512 sin sal vs artefactos BCrypt; query nativa Postgres rota contra MySQL; 3 triggers MySQL con lógica de notificaciones; Spring Boot 4.0.0-SNAPSHOT.
- Deuda anotada (no tocar aún, regla AGENTS.md): duplicación onboarding/admin 50-76%, componentes >1.000 líneas, polling 3s, contrato "Turnos Afectados" por string con emojis, código muerto (nginx/, socket.js, login-legacy, SP calendario).
- **Checkpoint presentado al usuario** con preguntas críticas (PII, estados canónicos, esquema objetivo, triggers→Java, bug autorización MEDICO, destino backend). A la espera de confirmación para Fase 2.

**Decisiones del checkpoint (usuario):**
- Fase 2 montada **directo sobre Postgres** (se adelanta la migración).
- PII: **anonimizar como iteración** — local sólo con datos ficticios; eliminar/reemplazar archivos con PII real antes del deploy (queda como iteración Fase 5).

## 2026-06-11 — Fase 2: Montaje local sobre Postgres COMPLETADA

Rama `pilot/fase2-local-postgres`. Detalle reproducible en `.pilot/ENTORNO.md`.

- **Toolchain:** no había JDK → instalado Temurin 21 (winget), JAVA_HOME fijado a nivel usuario. Node 22 ya estaba. Docker Desktop arrancado.
- **BD:** contenedor `huap-postgres` (postgres:16, base `innhosp`, volumen `huap-pgdata`).
- **Cambios mínimos (sólo en la rama):** driver `org.postgresql` en pom.xml; nuevo perfil `application-local.properties` (datasource Postgres + ddl-auto=update); `BaseDatosPostgres/seed_local_ficticio.sql`. Config MySQL original intacta. No se tocó código Java ni front.
- **Esquema:** Hibernate 7.1.8 creó las 17 tablas en Postgres sin errores. `viewPersonal`→`viewpersonal` (folding); reinicio limpio confirmado.
- **Seed ficticio:** 2 servicios + 7 funcionarios (RUT válido módulo 11, clave `huap2025` = SHA-512). Sin PII real.
- **Smoke verificado:** login JEFATURA/MEDICO OK, clave mala→401, CORS para origin 5173 OK, frontend sirve la app, reinicio backend limpio.
- **App navegable:** frontend http://localhost:5173, backend :8080, Postgres :5432.
- **Deuda anotada:** sin triggers (notificaciones de solicitudes a consolidar en Java), query nativa `findSolicitudCountsByServicioGroupedByDate` rota (tabla `personal`), turnos vacíos (se crean por onboarding).
- **Checkpoint Fase 2 presentado.** A la espera de revisión visual del usuario antes de Fase 3 (pruebas).

## 2026-06-11 — PIVOTE: la base real es la rama Sprint2 (repo Diego9028)

El usuario aclara que el estudio debía hacerse sobre `Sprint2` de https://github.com/Diego9028/Sistema-de-gestion-de-turnos-v2 (el remoto ya apuntaba ahí). Se preservaron `.claude/`, `.pilot/`, `AGENTS.md`, `CLAUDE.md`, `.gitignore`, seed y perfil local (todos untracked). El montaje sobre `main` queda obsoleto.

**Diferencias main → Sprint2 (66 commits, 352 archivos, +19.689/−61.347):**
- Dominio remodelado con relaciones JPA reales: `Funcionario` (reemplaza viewPersonal), `RolSistema` (ADMINISTRADOR/USUARIO), `RolServicio` (JEFATURA/SUBROGANTE/MEDICO), `ServiciosFuncionario` (M2M con rol por servicio), `Puesto` (antes Piso), módulo `Planificacion`+`PlanificacionAsignacion`, `Plantilla/PlantillaDia/PlantillaTurno`, `Solicitud2`, `TipoSolicitud`, `Notificacion2`, `OfertaGeneral`, `Postulacion`, `Bitacora`. Soft-delete `eliminado` en entidades clave.
- **API v2** (`/api/v2`), BD nueva `innhosp2`.
- Seguridad muy mejorada: BCrypt(12) con fallback SHA-512 legacy (DelegatingPasswordEncoder), autorización por roles en SecurityConfig (paths global-admin vs service-admin), bloqueo por intentos fallidos (LoginAttemptService), headers HSTS/CSP/frame-deny, GlobalExceptionHandler, login en 2 pasos (preAuthToken → select-service → JWT con rol+rolSistema+servicioId), ownership checks en update de funcionario.
- `docker-compose.dev.yml` autocontenido (MySQL 8 + backend + db-seeder + frontend).
- SQL viejos movidos a `BaseDatosMySQL/Datos antiguos/`; nuevos `poblar_innhosp2.sql` y `setup_personal_aux.sql`.
- ⚠ `poblar_innhosp2.sql` **mantiene PII real** (mismos médicos del HUAP con RUT real). La iteración de anonimización sigue vigente.
- ⚠ Sigue en Spring Boot 4.0.0-SNAPSHOT; `application.properties` ahora hardcodea root/1234 sin variables de entorno (regresión de higiene).

**Re-montaje (Fase 2 bis) COMPLETADO sobre Sprint2:**
- Rama de trabajo `pilot/sprint2-local-postgres` (Sprint2 queda prístina).
- BD `innhosp2` en el mismo contenedor `huap-postgres` (la `innhosp` v1 se eliminó).
- pom.xml + perfil local re-aplicados; backend creó las 18 tablas v2 en Postgres sin errores.
- Seed ficticio v2 nuevo (9 funcionarios, 3 servicios, roles sistema/servicio, Diego multi-servicio, plantillas con secuencias, 15 turnos demo junio 2026). Sin PII real.
- Smoke OK: login 2 pasos, multi-servicio, endpoint protegido con JWT (10 turnos), 401 sin token/credenciales malas, Vite+CORS OK.

## 2026-06-11 — Fase 4: Feedback del usuario (dominio de turnos y rotativas)

El usuario (dueño del dominio) explica el problema real que el sistema intenta resolver y dónde se queda corto:

1. **Conceptos**: un *turno* es el bloque de tiempo a cubrir (12h, 24h). Una *rotativa* es la forma de distribuir a los equipos que cubren esos turnos. Ejemplos reales: *turno volante* = dos turnos seguidos (día y noche) **cada 6 días**; *turno III* = todos los miércoles del mes **excepto cuando el volante pasa por él** (precedencia entre rotativas).
2. **Enfoque del sistema**: crear las semanas en que las rotativas "dan toda la vuelta" (ciclo completo / LCM) y subir todas las rotativas para completar los turnos de la unidad. Buena intención, no lo resuelve.
3. **Posiciones**: cada rotativa tiene N posiciones ("sala hombres/sala mujeres", pero también "primer ayudante", "urgenciólogo 1/2", "médico general 1", "sala 1/2..."). El sistema lo fuerza dentro del molde de rotativas/puestos y no lo resuelve bien.
4. **Horas variables por calendario**: misma rotativa parte 08:00-20:00 en semana y **09:00-20:00 sáb/dom/festivo** → cambia el conteo de horas (necesario) e **impide "clonar" calendarios** hacia adelante (los feriados son ocasionales); por eso no basta con el "tipo de turno" de horas fijas.
5. **Responsive**: el sistema está hecho totalmente para celular; falta capa responsive para web de PC.

**Verificación en código (Sprint2)**: el ajuste 08→09 en finde/feriado SÍ existe al materializar (TurnoService.ajustarHoraInicioParaFinDeSemanaOFeriado:96, invocado por GestionTurnoService:139 vía saveTurno). Las brechas estructurales reales: ciclos forzados a semanas completas (plantilla.semanas; el volante "cada 6 días" no cabe), sin precedencia/override entre rotativas, planificacion_asignacion es 1 plantilla→1 funcionario→1 puesto (sin posiciones por rotativa ni desfases de equipo), puestos mezclan lugar físico con posición funcional, y plantilla_turno tiene horas fijas (el ajuste es un parche al guardar, el conteo de horas debe salir de los turnos materializados).

→ Alimenta REQUERIMIENTOS.md (iteración Fase 5). Checkpoint con preguntas presentado al usuario.

**Respuestas del usuario (checkpoint de requerimientos):** It-A primero; regla 09:00 al diurno especial Y la noche previa termina 09:00 (nocturno de 13 h); el volante es UN ejemplo — soportar muchos patrones (composición); precedencia → se reubica/compensa. REQUERIMIENTOS.md y PLAN.md actualizados; plan aprobado.

## 2026-06-11 — It-A E1+E2 COMPLETADOS (motor de rotativas)

Rama `pilot/sprint2-itA-motor-rotativas`, commits `3609f49` (montaje) y `659c03c` (motor).

- **E1 esquema:** Plantilla +ciclo_dias/anclaje/prioridad; PlantillaTurno +horario especial; PlantillaPosicion y Reubicacion nuevas; PlanificacionAsignacion +posición opcional. Hibernate migró innhosp2 en caliente; backfill + rotativas demo en seed.
- **E2 motor:** RotativaEngine puro con 9/9 tests TDD. Integrado a PlanificacionService (preview, horizonte LCM, reubicaciones, sin exigencia de lunes). Controller acepta horizonteDias/preview.
- **Hallazgo en datos reales:** la UI ya creaba patrones con 2 bloques en el mismo día ("Turno Martes" del usuario) → el motor se corrigió para múltiples tipos por día (caso volante día+noche seguidos). Incidente de seed: el INSERT demo chocó con esa plantilla id=4 creada por UI; reparado quirúrgicamente (filas 105-110 eliminadas, volante recreado como id=6).
- **Verificación E2E real:** preview 42 días (LCM 6,7), 19 turnos, 229 h, 1 absorción (Valentina, mié 15-jul, 12 h) → generación persistió 19 turnos + reubicación PENDIENTE. El nocturno del 15-jul salió de 13 h porque el motor detectó el feriado real 16-jul (Virgen del Carmen) vía HolidayService.
- **Pendiente It-A:** E3 (endpoints reubicaciones + CRUD posiciones + seguridad), E4 (UI mínima: creador con ciclo/prioridad/posiciones, preview, bandeja reubicaciones), E5 (verificación + smoke E2E completo).
- **Checkpoint E2 presentado al usuario.** → Usuario: "continua".

## 2026-06-11 — It-A E3+E4 COMPLETADOS (API + UI mínima), commit 19a0242

- **E3:** ReubicacionController/Service (listar por servicio+estado, resolver asignando turno VACANTE con validación de choques, descartar con nota); posiciones CRUD bajo plantillas; PlantillaService con campos It-A y validación de ciclo; asignaciones por posición; SecurityConfig: reubicaciones = service-admin.
- **E4:** editor de rotativas con patrón semanal/ciclo-libre + prioridad + posiciones; grid "Día 1..N" para ciclos libres; previsualización REAL del motor en el modal de generar (LCM, horas por calendario, absorciones); bandeja Reubicaciones de jefatura cableada en Prop4. Build de Vite verde.
- **Smoke E2E:** plantilla volante expone cicloDias=6/anclaje/prioridad/posiciones; bandeja listó la absorción del 15-jul; resolver asignó a la desplazada el vacante más cercano (BD consistente: turno asignado + reubicación RESUELTA); MEDICO bloqueado en escritura (401/403).
- **Hallazgo de integración:** el DTO de turnos vacantes usa `id` (no `idTurno`) y `nombrePuesto` plano — la vista se ajustó.
- **Deuda E4b:** asignación POR POSICIÓN en la vista Planificación (API lista, UI pendiente). Pendiente E5 (verificación completa + revisión visual del usuario).
