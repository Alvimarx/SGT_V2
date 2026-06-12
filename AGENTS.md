# AGENTS.md — Bootstrap del proyecto

Plantilla para dejar en la raíz de cualquier repo que se adopte con el pipeline **repo-pilot**. Claude Code la lee vía el `@AGENTS.md` del `CLAUDE.md` que está al lado. Otras herramientas (Codex, Cursor) la leen directo.

## Qué hacer al iniciar una sesión

1. **Revisa si existe `.pilot/`** en la raíz del repo.  
     
   - **Si existe:** lee `.pilot/BITACORA.md` y `.pilot/PLAN.md`, resume en 3 líneas en qué fase quedó el trabajo y cuál es el siguiente paso concreto. Espera confirmación antes de seguir. NO reinicies el pipeline desde cero.  
   - **Si no existe:** estamos partiendo. Invoca el skill `repo-pilot` y arranca en su Fase 0 (confirmar con el usuario la descripción del proyecto y hasta qué fase quiere llegar). NO levantes ni cambies nada sin esa confirmación.

   

2. **No avances de fase sin checkpoint.** El usuario quiere probar visualmente entre medio. Cada fase termina con resumen \+ pregunta de si se continúa.

## Pipeline (resumen — el detalle vive en el skill repo-pilot)

1. **Comprensión** → `.pilot/BRIEF.md`  
2. **Despliegue local** con datos ficticios verosímiles → `.pilot/ENTORNO.md`  
3. **Pruebas** (estático \+ suite existente \+ smoke tests E2E) → `.pilot/PRUEBAS.md`  
4. **Revisión visual** del usuario (fase pasiva, anotar feedback en BITACORA)  
5. **Iteración por etapas:** exploración → requerimientos → plan → ejecución TDD → verificación (una rama git por iteración)  
6. **Deploy** a Vercel \+ Neon (preview primero, prod solo con OK explícito) → `.pilot/DEPLOY.md`

## Herramientas y cuándo usar cada una

Este repo asume que están disponibles el skill **repo-pilot** (orquestador del pipeline) y el plugin **ECC (Everything Claude Code)**. Si **Superpowers** también está instalado, sus skills tienen prioridad en la fase de iteración. Regla general: repo-pilot define *qué fase* corresponde; ECC/Superpowers aportan *cómo ejecutar* cada fase con sus skills y agentes especializados.

| Fase repo-pilot | Capacidades de ECC a usar |
| :---- | :---- |
| Comprensión | Subagente de exploración/research; preferir investigación research-first antes de afirmar cosas del repo |
| Pruebas | Skills de testing/verificación de ECC (TDD, verification); ejecutar la security review de ECC sobre el repo para detectar secretos/vulnerabilidades antes de tocarlo |
| Iteración → exploración/requerimientos/plan | `/ecc:plan` con el subagente *planner* (riesgos, dependencias, breakdown por fases). Si hay Superpowers, usar su `brainstorming` y `writing-plans` en su lugar |
| Iteración → ejecución | Skill de ECC `tdd-workflow` (o la TDD de Superpowers): rojo → verde → refactor, un commit por etapa |
| Iteración → backend/API | Skill `api-design` de ECC para endpoints/contratos |
| Iteración → frontend | Skill de frontend design de ECC para UI/UX y accesibilidad |
| Verificación / pre-deploy | `/verify` y la security review de ECC sobre el diff antes de mergear o desplegar |

Si una capacidad nombrada no existe en la instalación actual, seguir con el flujo autocontenido de repo-pilot y avisarlo — no inventar comandos.

### MCP esperadas para el deploy (Fase 6\)

- **Vercel** (`https://mcp.vercel.com`) y **Neon** (`https://mcp.neon.tech/mcp`) deben estar conectadas en Claude Code. Verificar con `/mcp` al inicio de la Fase 6; si faltan, indicar al usuario los comandos `claude mcp add` y detenerse hasta que estén listas.

## Reglas duras (no negociables)

- **Producción requiere OK explícito en el mismo turno.** Nunca correr `vercel --prod`, `prisma migrate deploy` contra el branch main de Neon, ni borrar branches de Neon, sin confirmación directa.  
- **Snapshot antes de migrar** sobre una base de Neon con datos (branch copy-on-write o `pg_dump`).  
- **Datos ficticios solo en local/preview**, jamás en producción. Si el dominio es chileno, generar RUT con dígito verificador válido (módulo 11\) pero ficticio; datos clínicos siempre inventados.  
- **Nunca commitear `.env` ni credenciales.** No poner secretos en este archivo ni en CLAUDE.md.  
- **Lo fuera de alcance se anota en `.pilot/BITACORA.md` como deuda y se sigue** — no "arreglar de paso".

## Contexto específico de este proyecto

Completar al adoptar el repo (o dejar que la Fase 1 lo llene en BRIEF.md y resumirlo aquí).

- **Qué es:** *(una línea)*  
- **Stack:** *(lenguaje, framework, ORM, base de datos)*  
- **Objetivo de esta adopción:** *(¿solo entender? ¿local? ¿hasta prod en Vercel/Neon?)*  
- **Cambios en mente:** *(descripción aproximada, si los hay)*  
- **Particularidades:** *(reglas de dominio, estándares, cosas que no se deben tocar)*

