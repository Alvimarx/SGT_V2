---
description: Inicializa repo-pilot en el repo actual (crea AGENTS.md, CLAUDE.md y la carpeta .pilot/)
argument-hint: [descripción breve del proyecto y hasta qué fase llegar]
---

Vas a inicializar el pipeline **repo-pilot** en el repositorio actual. Ejecuta estos pasos en orden, sin saltarte ninguno:

## 1. Verifica que no exista ya una inicialización

Revisa si en la raíz del repo ya existen `AGENTS.md`, `CLAUDE.md` o la carpeta `.pilot/`.
- Si ya existe `.pilot/`, NO sobreescribas nada: avisa al usuario que el repo ya está inicializado, lee `.pilot/BITACORA.md` y resume en qué fase quedó. Detente acá.
- Si existe un `AGENTS.md` o `CLAUDE.md` previo (del propio proyecto), NO lo pises: muéstraselo al usuario y pregunta si quiere fusionar el bootstrap de repo-pilot dentro o crear los archivos con otro nombre. Espera respuesta.

## 2. Crea CLAUDE.md (si no existía uno propio)

Contenido exacto:

```markdown
# CLAUDE.md

Las instrucciones del proyecto viven en AGENTS.md (estándar cross-tool). Léelo completo al iniciar la sesión:

@AGENTS.md
```

## 3. Crea AGENTS.md

Usa como base la plantilla del skill `repo-pilot` (la versión completa con el bootstrap de sesión, el mapeo de fases a ECC/Superpowers, las MCP esperadas y las reglas duras). Si tienes acceso al archivo plantilla en el skill, cópialo; si no, reconstrúyelo con esa estructura.

Luego rellena la sección final **"Contexto específico de este proyecto"** con lo que el usuario haya pasado en los argumentos del comando:

Argumentos del usuario: $ARGUMENTS

Si los argumentos vienen vacíos o incompletos, deja los placeholders y dile al usuario que se completarán en la Fase 1 (Comprensión).

## 4. Crea la estructura .pilot/

```bash
mkdir -p .pilot
```

Crea `.pilot/BITACORA.md` con una primera entrada fechada que registre: fecha de inicialización, descripción inicial del proyecto (la de los argumentos) y el objetivo declarado (hasta qué fase llegar). Los demás archivos (BRIEF, ENTORNO, etc.) se irán creando en sus fases correspondientes.

## 5. Asegura el .gitignore

Agrega `.pilot/` y `.env*` al `.gitignore` si no están (salvo que el usuario indique que quiere versionar `.pilot/`). Crea el `.gitignore` si no existe.

## 6. Cierra y propón el siguiente paso

Muestra al usuario un resumen de lo creado y pregunta si quiere arrancar la **Fase 1 (Comprensión)** del skill repo-pilot ahora. NO avances a ninguna fase sin su confirmación.
