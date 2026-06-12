# BRIEF — Sistema de Gestión de Turnos HUAP (SGT)

> Fase 1 del pipeline repo-pilot. Generado 2026-06-11 a partir de exploración paralela
> (backend-dominio, backend-api-reglas, frontend, base-datos, infra-riesgos).

---

## ⚠ ADDENDUM 2026-06-11 — La base real del trabajo es la rama `Sprint2`

Este BRIEF describe la rama `main`. El usuario aclaró que el estudio corresponde a **`Sprint2`**
(66 commits / 352 archivos por delante; prácticamente una reescritura). Cambios clave respecto
a lo descrito abajo — el detalle vive en `.pilot/BITACORA.md` (entrada "PIVOTE"):

- **Dominio remodelado** con FKs reales: `Funcionario` + `RolSistema` (ADMINISTRADOR/USUARIO) +
  `RolServicio` (JEFATURA/SUBROGANTE/MEDICO) + `ServiciosFuncionario` (M2M por servicio);
  `Puesto` (ex Piso); módulo nuevo `Planificacion`/`PlanificacionAsignacion`;
  `Plantilla`→`PlantillaDia`→`PlantillaTurno` (la generación de turnos ya NO depende de matrices JSON en el front);
  `Solicitud2`/`TipoSolicitud`/`Notificacion2`/`OfertaGeneral`/`Postulacion`; soft-delete `eliminado`.
- **API v2** (`/api/v2`) y BD **`innhosp2`**.
- **Seguridad corregida en gran parte**: BCrypt(12)+fallback SHA-512, autorización por roles en
  SecurityConfig, bloqueo por intentos fallidos, headers HSTS/CSP, GlobalExceptionHandler,
  login en 2 pasos con preAuthToken y selección de servicio, ownership checks.
  → Varios riesgos críticos del análisis de `main` (puntos 2 y 3 de §6) están mitigados en Sprint2.
- **Persisten**: Spring Boot 4.0.0-SNAPSHOT, **PII real en `poblar_innhosp2.sql`** (punto 1 de §6
  sigue vigente), credenciales hardcodeadas (`application.properties` ahora con root/1234 directo).
- Secciones §4 y §5 de este documento (modelo y reglas v1) quedan como referencia histórica de `main`.

---

## 1. Qué es

Sistema web de gestión de turnos médicos para el **Hospital de Urgencia Asistencia Pública (HUAP, Chile)**. Proyecto universitario (paquete `com.pingeso.HUAP` — PINGESO). Permite a jefaturas de servicio configurar pisos, tipos de turno y plantillas, generar calendarios de turnos, asignarlos a médicos, y a los médicos solicitar coberturas, permisos, intercambios, ofertas y devolución de turnos, con aprobación de jefatura, notificaciones por polling y bitácora de eventos. Responsive móvil (CSS artesanal por dispositivo + gestos táctiles a mano en el calendario).

## 2. Stack

| Capa | Tecnología | Nota |
|---|---|---|
| Backend | Java 21, Spring Boot **4.0.0-SNAPSHOT** (¡inestable!), JPA/Hibernate, Spring Security + JJWT 0.12.5, Maven | `huap_backend/` |
| Frontend | React 19, Vite 7, react-router 7, axios, dayjs, react-responsive. Tailwind instalado pero casi sin uso (~61 CSS con @media en carpetas `css/movil|tablet|pc`) | `sgt-huap_frontend/`. Sin TypeScript, sin tests |
| BD | MySQL 8, base `innhosp`. Sin Flyway/Liquibase; esquema por scripts manuales + `ddl-auto=update` | **Nació en Postgres** (comentario en `pom.xml:50`) |
| Infra | docker-compose: Apache LB (host 5173→80) + 3 backends + 3 frontends; MySQL externo en host. `nginx/` es config muerta; INFORME_PROYECTO.md está desactualizado (describe nginx) | No funciona tal cual en Windows (DB_HOST con gateways Linux) |

## 3. Mapa de carpetas

```
├── huap_backend/          # Spring Boot. Config/ Controller/ DTO/ Entity/ Repository/ Security/ Service/ Utils/
│   └── src/test/          # 15 clases, ~305 @Test (JUnit5+Mockito) sobre Services. Dockerfile compila con -DskipTests
├── sgt-huap_frontend/     # React. components/{Administracion,Calendario,Login,Menu,Notificaciones,Solicitudes,Turnos,...}
│                          # context/ services/ utils/ (PlantillaEngine.js = motor de generación de turnos EN CLIENTE)
├── BaseDatosMySQL/        # 3 familias de scripts DDL incompatibles entre sí + poblados (¡CON DATOS REALES!)
├── archivos_marcelo/      # Dump Navicat de PRODUCCIÓN real (128 servicios reales, estructura personal ~36k registros)
├── apache/                # LB vigente  |  nginx/ → config muerta
├── volcado_completo.sql   # mysqldump más actual: tabla `personal` con columnas extra (telefono, email, horas_asignadas…)
└── docker-compose.yml     # 7 contenedores, secretos en claro
```

## 4. Modelo de datos (16 entidades JPA)

- **`viewPersonal`** (PersonalEntity — es TABLA pese al nombre): personal con `rol` (JEFATURA/SUBROGANTE/MEDICO), `rut`+`dv`, `clave` (hash), `jefatura`, FKs *sueltas* (Integer planos) a servicio/cargo/contrato/profesión.
- **`servicio`** + catálogos legacy `conf_*` (estados, profesión, tipocargo, tipocontrato, tipofuncionario — 3 sin entidad JPA).
- **Estructura**: `pisos` → `plantilla_piso` → `plantilla_piso_linea` (`matriz_semana` JSON); `categoria_tipo_turno` → `tipo_turno` (`matriz_patron` JSON) → `turno_base`; `vinculo_turno_rotativa` (tabla sidecar turno↔tipo).
- **Operación**: `turnos` (con `id_medico` Long plano sin FK y `id_piso` **String** que mezcla id y nombre), `solicitudes` (+M2M `solicitud_turnos_afectados`, creada solo por ddl-auto), `turnos_solicitados`, `notificacion`, `bitacora_de_eventos`.
- **Sin enums Java**: estados como String con casing inconsistente — turnos: `DISPONIBLE/ASIGNADO/PENDIENTE` vs `Asignado/Disponible/Sin asignar` (y un SP filtra `'Activo'` que nadie escribe); solicitudes: `Pendiente/Aprobado(a)/Rechazado(a)`.
- **Lógica en BD MySQL**: 3 triggers (notificaciones de solicitudes, autoservicio en turno_base) + 2 stored procedures — compiten con la lógica Java.

## 5. Reglas de negocio detectadas

1. **Roles**: el rol del JWT se deriva de `jefatura==1 → JEFATURA`, si no `MEDICO`. SUBROGANTE está autorizado en SecurityConfig pero **nunca se emite**. Multi-perfil por RUT (un RUT puede pertenecer a varios servicios; selector al login).
2. **Generación de calendario EN EL FRONTEND**: `PlantillaEngine.js` resuelve matrices de patrón (ciclo anclado al lunes, prioridades por categoría + interna), detecta turnos nocturnos (fin < inicio → +1 día) y crea turnos vía **lotes de 50 POSTs individuales** (no hay endpoint bulk). Backend solo aporta `check-conflicts` y `delete-range`.
3. **Ajustes por feriado/fin de semana** (backend, `TurnoService`): día asistencial parte 08:00 (semana) / 09:00 (finde-feriado); ajustes automáticos de horas al guardar. Feriados chilenos desde API Boostr con cache y fallback 2025-2026 hardcodeado.
4. **Cobertura**: un día de piso se considera cubierto con ≥ **22.9 h** de unión de intervalos de turnos asignados. El semáforo del admin se recalcula en cliente con reglas propias (pueden divergir).
5. **Flujo de solicitudes**: tipos *cobertura, permiso (con subtipos licencia/feriado legal/etc.), intercambio, oferta (dirigida o broadcast), botar turno*. `Pendiente → Aprobado/Rechazado` por Jefatura; al aprobar se ejecutan los efectos (asignar/liberar/swap/transferir) y se auto-rechazan solicitudes competidoras del mismo turno.
6. **Validaciones que NO existen**: solapamiento de turnos por médico, horas máximas, descansos mínimos. `horas_contratadas` hardcodeado en 160 para estadísticas.
7. **Notificaciones**: solo las genera `AlterarTurnoService` (asignar/reasignar/desasignar/cambiar horas); el flujo de solicitudes solo deja bitácora (los triggers MySQL sí notifican — duplicidad latente). Entrega por polling (3s solicitudes, 15s notificaciones). Sin SSE/WebSocket.

## 6. Riesgos priorizados

### Críticos (bloquean publicar/desplegar tal cual)
1. **PII REAL versionada**: ~60 médicos reales del HUAP (nombre+RUT+DV) en `crear_poblado_mysql.sql`; 128 servicios reales y emails/teléfonos en `volcado_completo.sql` y `archivos_marcelo/`; `Formato_Claves.txt` documenta el algoritmo de contraseñas (3 letras apellido + 3 dígitos RUT) → **permite derivar credenciales reales de funcionarios**. Riesgo Ley 19.628. Purgar/anonimizar antes de cualquier deploy o repo público.
2. **Contraseñas SHA-512 sin sal** (`SecurityConfig.java:36`); conviven artefactos BCrypt (`update_claves_BCRYPT.sql`, `PasswordHashGenerator`) — inconsistencia que puede tener el login roto según qué hashes haya en BD.
3. **Autorización insuficiente**: sin `@PreAuthorize`; cualquier autenticado (incl. MEDICO) puede crear/borrar turnos, `DELETE /servicios/{id}/limpiar` (borrado masivo), aprobar solicitudes (`PUT /solicitudes/{id}/estado` permite MEDICO); la respuesta de intercambio no verifica que responda el receptor; rutas admin del front permiten MEDICO (`App.jsx:57-75`).
4. **Secretos hardcodeados**: JWT_SECRET y DB root/secret en docker-compose, properties y código. Rotar todo.

### Altos
5. Spring Boot **4.0.0-SNAPSHOT** → fijar a release estable (3.5.x). Builds hoy no reproducibles.
6. Endpoint roto en producción: `SolicitudRepository.findSolicitudCountsByServicioGroupedByDate` usa sintaxis **Postgres** (`to_char`, `::date`) y tabla `personal` inexistente — falla contra MySQL; usado por `PersonalService.java:473`. (Al migrar a Postgres casi se arregla solo.)
7. `ddl-auto=update` en producción con 3 backends concurrentes; sin herramienta de migraciones; **fuente de verdad del esquema ambigua** (4 scripts + volcado + lo que Hibernate haya creado).
8. Tres efectos transaccionales con try/catch que tragan excepciones → aprobaciones a medias sin rollback.
9. API productiva en HTTP plano hacia IP pública; JWT en localStorage; `/balancer-manager` y `/server-status` expuestos sin restricción.

### Deuda relevante
10. Componentes monolíticos (CalendarView 1.542 líneas; Calendario 1.425; AdminPage 1.047) y duplicación 50-76% entre wizard de onboarding y herramientas admin.
11. Contrato frágil: turnos afectados de un permiso serializados como **texto con emojis** dentro de `descripcion` y re-parseados por string en 2 componentes.
12. Polling agresivo + descargas globales (`GET /turnos/`, `GET /usuarios`) filtradas en cliente — posible fuga entre servicios.
13. Código muerto abundante: nginx/, socket.js, login-legacy, `/usuarios/register` (permitAll sin endpoint), SP de calendario, `actualizarAceptacionMedico` (la única versión que valida al receptor), rol SUBROGANTE, etc.
14. Tests backend no corren en build (`-DskipTests`), test de contexto comentado; frontend sin tests.

## 7. Implicancias para los objetivos del usuario

### Migración MySQL → Postgres (objetivo central) — **muy factible**
- El proyecto nació en Postgres; JPA + naming strategy estándar portan casi directo. Columnas JSON → `jsonb` sin tocar Java.
- Trabajo real: (a) decidir fuente de verdad del esquema (recomendación: el modelo JPA + `volcado_completo.sql` para columnas extra); (b) `viewPersonal` camelCase → renombrar a snake_case o comillas dobles en todo; (c) portar o **absorber en Java** los 3 triggers (recomendado: Java, evita duplicidad de notificaciones); (d) reescribir seeds con datos ficticios (obligatorio igual por la PII); (e) TINYINT(1)→boolean, `ON UPDATE CURRENT_TIMESTAMP`→trigger o `@PreUpdate`; (f) borrar/corregir las 2 queries nativas.
- Driver: cambiar `mysql-connector-j` → `postgresql` en pom + URL. Hibernate autodetecta dialecto.

### Montaje local (Fase 2) — ruta recomendada SIN docker-compose
`mvnw spring-boot:run` + MySQL/Postgres local + `npm run dev` (Vite ya tiene proxy `/api`→8080). El compose actual no funciona en Windows (DB_HOST apunta a gateways Linux; 6 imágenes pesadas; arquitectura 3+3 sobredimensionada para evaluación).

### Re-despliegue (Fase 6) — decisión pendiente
Vercel no hospeda Spring Boot. Opciones: frontend en Vercel + BD en Neon + **backend en Render/Railway/Fly** (mantener Java, lo más sencillo), o reescritura del backend (caro, innecesario). Decidir en su momento.

## 8. Preguntas abiertas para el usuario (las críticas)

1. **¿Los datos reales del HUAP pueden eliminarse del repo** (y eventualmente del historial git)? Es prerrequisito legal/ético para desplegar.
2. ¿Conjunto canónico de estados de turno? (`ASIGNADO` vs `Asignado` vs `Sin asignar`…) — hay que normalizarlo en la migración.
3. ¿El esquema objetivo incluye las columnas extra de `volcado_completo.sql` (telefono, email, horas_asignadas…)?
4. ¿Notificaciones: consolidar en Java (recomendado) o portar triggers a PL/pgSQL?
5. ¿Es intencional que MEDICO pueda aprobar solicitudes y acceder a herramientas de configuración? (Parece bug de autorización.)
6. ¿Destino del backend en el re-despliegue (Render/Railway/Fly)?
