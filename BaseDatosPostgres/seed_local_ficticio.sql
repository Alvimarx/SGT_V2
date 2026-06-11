-- Seed LOCAL de datos FICTICIOS para PostgreSQL — rama Sprint2 (esquema v2 / innhosp2).
-- Espejo de la estructura de BaseDatosMySQL/poblar_innhosp2.sql, pero SIN PII real:
-- todas las personas son inventadas (RUT valido modulo 11, ficticio).
-- Clave de TODOS: huap2025  (SHA-512 hex sin sal — el DelegatingPasswordEncoder la valida como hash legacy)
-- PRE-REQUISITO: backend Sprint2 iniciado al menos una vez con perfil 'local' (Hibernate crea las tablas).
-- Reejecutable: limpia y repuebla.

BEGIN;

TRUNCATE TABLE notificacion2, bitacora_eventos, solicitudes, postulacion_oferta, oferta_general,
  planificacion_asignacion, planificacion, turnos, plantilla_secuencia_dias, plantilla_turno,
  plantilla, servicios_funcionario, puestos, funcionario, servicios, rol_servicio, rol_sistema,
  tipo_solicitud RESTART IDENTITY CASCADE;

-- 1. ROL_SISTEMA (rol global; ADMINISTRADOR = super-admin del sistema)
INSERT INTO rol_sistema (id_rol_sistema, nombre_rol) VALUES
  (1, 'ADMINISTRADOR'),
  (2, 'USUARIO');

-- 2. ROL_SERVICIO (va al JWT tras seleccionar servicio: JEFATURA/SUBROGANTE/MEDICO)
INSERT INTO rol_servicio (id_rol_servicio, nombre_rol) VALUES
  (1, 'JEFATURA'),
  (2, 'SUBROGANTE'),
  (3, 'MEDICO');

-- 3. SERVICIOS
INSERT INTO servicios (id_servicio, nombre, eliminado) VALUES
  (1, 'Medicina Interna', false),
  (2, 'Enfermeria',       false),
  (3, 'Cirugia',          false);

-- 4. FUNCIONARIO (clave = SHA-512('huap2025'); estado 1 = activo)
INSERT INTO funcionario (id_funcionario, nombre, apel_pat, apel_mat, rut, dv, clave, estado, eliminado, profesion, id_rol_sistema) VALUES
  (1, 'Carolina',  'Fuentes',   'Reyes',   '24100002', '8', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Internista',  1),
  (2, 'Diego',     'Salazar',   'Munoz',   '24100003', '6', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Internista',  2),
  (3, 'Valentina', 'Rojas',     'Perez',   '24100004', '4', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Internista',  2),
  (4, 'Matias',    'Contreras', 'Soto',    '24100005', '2', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Internista',  2),
  (5, 'Andres',    'Morales',   'Vega',    '24100006', '0', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Enfermero Supervisor', 2),
  (6, 'Francisca', 'Tapia',     'Lillo',   '24100007', '9', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Enfermera Coordinadora', 2),
  (7, 'Sebastian', 'Nunez',     'Cariola', '24100008', '7', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Enfermero Clinico',  2),
  (8, 'Ignacia',   'Carvajal',  'Bravo',   '24100009', '5', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Cirujano',    2),
  (9, 'Tomas',     'Riquelme',  'Paz',     '24100010', '9', '560c4bda6fb495087a5b01a914db50999ad7310d09788c1611af41c15f820fa69542434a0164e5bce8ebcc63ce6cc3bea034d6639f16463e37e29ba3a6344e48', 1, false, 'Medico Cirujano',    2);

-- 5. SERVICIOS_FUNCIONARIO (membresia + rol por servicio; Diego esta en 2 servicios -> ejercita select-service)
INSERT INTO servicios_funcionario (id_funcionario, id_servicio, id_rol_servicio) VALUES
  (1, 1, 1),  -- Carolina  JEFATURA   Medicina Interna
  (2, 1, 3),  -- Diego     MEDICO     Medicina Interna
  (3, 1, 3),  -- Valentina MEDICO     Medicina Interna
  (4, 1, 3),  -- Matias    MEDICO     Medicina Interna
  (5, 2, 1),  -- Andres    JEFATURA   Enfermeria
  (6, 2, 2),  -- Francisca SUBROGANTE Enfermeria
  (7, 2, 3),  -- Sebastian MEDICO     Enfermeria
  (8, 3, 1),  -- Ignacia   JEFATURA   Cirugia
  (9, 3, 3),  -- Tomas     MEDICO     Cirugia
  (2, 3, 3);  -- Diego     MEDICO     Cirugia (multi-servicio)

-- 6. PUESTOS (ids explicitos para referenciarlos en turnos)
INSERT INTO puestos (id, nombre, eliminado, id_servicio) VALUES
  (1, 'Sala Hombres',            false, 1),
  (2, 'Sala Mujeres',            false, 1),
  (3, 'Urgencia Interna',        false, 1),
  (4, 'Puesto A',                false, 2),
  (5, 'Puesto B',                false, 2),
  (6, 'Pabellon Central',        false, 3),
  (7, 'Recuperacion',            false, 3),
  (8, 'Pre-Quirurgico',          false, 3);

-- 7. TIPO_SOLICITUD (1=Permiso 2=Botar turno 3=Cobertura 4=Intercambio 5=Oferta Particular)
INSERT INTO tipo_solicitud (id_tipo_solicitud, tipo) VALUES
  (1, 1), (2, 2), (3, 3), (4, 4), (5, 5);

-- 8. PLANTILLA (ciclos de rotacion por servicio)
INSERT INTO plantilla (id_plantilla, id_servicio, nombre, semanas, eliminado) VALUES
  (1, 1, 'Plantilla Estandar - Medicina Interna', 4, false),
  (2, 2, 'Plantilla Estandar - Enfermeria',       4, false),
  (3, 3, 'Plantilla Estandar - Cirugia',          2, false);

-- 9. PLANTILLA_TURNO (catalogo de tipos de turno por servicio)
INSERT INTO plantilla_turno (id_plantilla_turno, nombre, hora_inicio, hora_termino, id_servicio, eliminado) VALUES
  (1, 'Diurno MI',    '08:00', '20:00', 1, false),
  (2, 'Nocturno MI',  '20:00', '08:00', 1, false),
  (3, 'Diurno ENF',   '08:00', '20:00', 2, false),
  (4, 'Nocturno ENF', '20:00', '08:00', 2, false),
  (5, 'Diurno CIR',   '08:00', '20:00', 3, false),
  (6, 'Nocturno CIR', '20:00', '08:00', 3, false);

-- 10. PLANTILLA_SECUENCIA_DIAS (patron 0-based; NULL = dia libre)
-- Medicina Interna (4 semanas): 2D,2N,3L x 4
INSERT INTO plantilla_secuencia_dias (id_plantilla, dia_index, id_plantilla_turno) VALUES
  (1, 0, 1),(1, 1, 1),(1, 2, 2),(1, 3, 2),(1, 4, NULL),(1, 5, NULL),(1, 6, NULL),
  (1, 7, 1),(1, 8, 1),(1, 9, 2),(1,10, 2),(1,11, NULL),(1,12, NULL),(1,13, NULL),
  (1,14, 1),(1,15, 1),(1,16, 2),(1,17, 2),(1,18, NULL),(1,19, NULL),(1,20, NULL),
  (1,21, 1),(1,22, 1),(1,23, 2),(1,24, 2),(1,25, NULL),(1,26, NULL),(1,27, NULL),
-- Enfermeria (4 semanas): D,N,2L x 7
  (2, 0, 3),(2, 1, 4),(2, 2, NULL),(2, 3, NULL),
  (2, 4, 3),(2, 5, 4),(2, 6, NULL),(2, 7, NULL),
  (2, 8, 3),(2, 9, 4),(2,10, NULL),(2,11, NULL),
  (2,12, 3),(2,13, 4),(2,14, NULL),(2,15, NULL),
  (2,16, 3),(2,17, 4),(2,18, NULL),(2,19, NULL),
  (2,20, 3),(2,21, 4),(2,22, NULL),(2,23, NULL),
  (2,24, 3),(2,25, 4),(2,26, NULL),(2,27, NULL),
-- Cirugia (2 semanas): 2D,N,4L x 2
  (3, 0, 5),(3, 1, 5),(3, 2, 6),(3, 3, NULL),(3, 4, NULL),(3, 5, NULL),(3, 6, NULL),
  (3, 7, 5),(3, 8, 5),(3, 9, 6),(3,10, NULL),(3,11, NULL),(3,12, NULL),(3,13, NULL);

-- 11. TURNOS demo (junio 2026, alrededor de hoy 2026-06-11; id_funcionario NULL = turno libre)
INSERT INTO turnos (id_turno, dia_inicio_turno, dia_final_turno, hora_inicio, hora_fin, eliminado, id_funcionario, id_servicio, id_puesto, id_plantilla, id_tipo_turno) VALUES
-- Medicina Interna
  (1,  '2026-06-08', '2026-06-08', '08:00', '20:00', false, 2,    1, 1, 1, 1),
  (2,  '2026-06-09', '2026-06-09', '08:00', '20:00', false, 3,    1, 1, 1, 1),
  (3,  '2026-06-10', '2026-06-11', '20:00', '08:00', false, 4,    1, 1, 1, 2),
  (4,  '2026-06-11', '2026-06-11', '08:00', '20:00', false, 2,    1, 2, 1, 1),
  (5,  '2026-06-11', '2026-06-12', '20:00', '08:00', false, NULL, 1, 1, 1, 2),
  (6,  '2026-06-12', '2026-06-12', '08:00', '20:00', false, NULL, 1, 1, 1, 1),
  (7,  '2026-06-13', '2026-06-13', '08:00', '20:00', false, 3,    1, 3, 1, 1),
  (8,  '2026-06-15', '2026-06-15', '08:00', '20:00', false, 4,    1, 1, 1, 1),
  (9,  '2026-06-16', '2026-06-17', '20:00', '08:00', false, NULL, 1, 2, 1, 2),
  (10, '2026-06-18', '2026-06-18', '08:00', '20:00', false, 2,    1, 1, 1, 1),
-- Enfermeria
  (11, '2026-06-11', '2026-06-11', '08:00', '20:00', false, 7,    2, 4, 2, 3),
  (12, '2026-06-12', '2026-06-13', '20:00', '08:00', false, NULL, 2, 5, 2, 4),
-- Cirugia (Diego id=2 tambien aparece aqui: multi-servicio)
  (13, '2026-06-11', '2026-06-11', '08:00', '20:00', false, 9,    3, 6, 3, 5),
  (14, '2026-06-12', '2026-06-12', '08:00', '20:00', false, 2,    3, 7, 3, 5),
  (15, '2026-06-13', '2026-06-14', '20:00', '08:00', false, NULL, 3, 6, 3, 6);

-- Ajustar las secuencias IDENTITY tras inserts con ID explicito
SELECT setval(pg_get_serial_sequence('rol_sistema','id_rol_sistema'),       (SELECT MAX(id_rol_sistema)       FROM rol_sistema));
SELECT setval(pg_get_serial_sequence('rol_servicio','id_rol_servicio'),     (SELECT MAX(id_rol_servicio)      FROM rol_servicio));
SELECT setval(pg_get_serial_sequence('servicios','id_servicio'),            (SELECT MAX(id_servicio)          FROM servicios));
SELECT setval(pg_get_serial_sequence('funcionario','id_funcionario'),       (SELECT MAX(id_funcionario)       FROM funcionario));
SELECT setval(pg_get_serial_sequence('tipo_solicitud','id_tipo_solicitud'), (SELECT MAX(id_tipo_solicitud)    FROM tipo_solicitud));
SELECT setval(pg_get_serial_sequence('plantilla','id_plantilla'),           (SELECT MAX(id_plantilla)         FROM plantilla));
SELECT setval(pg_get_serial_sequence('plantilla_turno','id_plantilla_turno'),(SELECT MAX(id_plantilla_turno)  FROM plantilla_turno));
SELECT setval(pg_get_serial_sequence('puestos','id'),                       (SELECT MAX(id)                   FROM puestos));
SELECT setval(pg_get_serial_sequence('turnos','id_turno'),                  (SELECT MAX(id_turno)             FROM turnos));

COMMIT;

-- ==========================================================================
-- It-A (motor de rotativas): horario especial + rotativas demo volante/fijo
-- Requiere el esquema con ciclo_dias/anclaje/prioridad, plantilla_posicion y
-- reubicacion (creado por Hibernate al arrancar el backend de la rama It-A).
-- ==========================================================================

-- Regla horaria (RF5): diurnos parten 09:00 en sab/dom/festivo; nocturnos que
-- amanecen en dia especial terminan 09:00 (turno de 13 h).
UPDATE plantilla SET ciclo_dias = semanas*7, anclaje='DIA_SEMANA', prioridad=0 WHERE ciclo_dias IS NULL;
UPDATE plantilla_turno SET hora_inicio_especial='09:00' WHERE hora_inicio='08:00' AND hora_inicio_especial IS NULL;
UPDATE plantilla_turno SET hora_fin_especial='09:00'    WHERE hora_termino='08:00' AND hora_fin_especial IS NULL;

-- Volante MI: ciclo de 6 dias anclado a fecha, prioridad 10, dia+noche EL MISMO dia.
INSERT INTO plantilla (id_plantilla, id_servicio, nombre, semanas, ciclo_dias, anclaje, prioridad, eliminado) VALUES
  (6, 1, 'Volante MI', 1, 6, 'FECHA_INICIO', 10, false);
INSERT INTO plantilla_secuencia_dias (id_plantilla, dia_index, id_plantilla_turno) VALUES
  (6,0,1),(6,0,2),(6,1,NULL),(6,2,NULL),(6,3,NULL),(6,4,NULL),(6,5,NULL);
INSERT INTO plantilla_posicion (id_plantilla, nombre, orden, desfase_dias, eliminado) VALUES
  (6, 'Urgenciologo 1', 1, 0, false);

-- Turno III MI: fijo semanal (miercoles diurno), prioridad 0.
INSERT INTO plantilla (id_plantilla, id_servicio, nombre, semanas, ciclo_dias, anclaje, prioridad, eliminado) VALUES
  (5, 1, 'Turno III', 1, 7, 'DIA_SEMANA', 0, false);
INSERT INTO plantilla_secuencia_dias (id_plantilla, dia_index, id_plantilla_turno) VALUES
  (5,0,NULL),(5,1,NULL),(5,2,1),(5,3,NULL),(5,4,NULL),(5,5,NULL),(5,6,NULL);

SELECT setval(pg_get_serial_sequence('plantilla','id_plantilla'), (SELECT MAX(id_plantilla) FROM plantilla));

-- Resumen
SELECT f.id_funcionario, f.nombre || ' ' || f.apel_pat AS funcionario, f.rut || '-' || f.dv AS rut,
       rs.nombre_rol AS rol_sistema,
       s.nombre AS servicio, rsv.nombre_rol AS rol_servicio
FROM funcionario f
JOIN rol_sistema rs ON rs.id_rol_sistema = f.id_rol_sistema
JOIN servicios_funcionario sf ON sf.id_funcionario = f.id_funcionario
JOIN servicios s ON s.id_servicio = sf.id_servicio
JOIN rol_servicio rsv ON rsv.id_rol_servicio = sf.id_rol_servicio
ORDER BY f.id_funcionario, s.id_servicio;
