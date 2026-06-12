---
name: sdd-spec-writing
description: Guia para escribir un spec.md de calidad en la Fase 1 (SPECIFY) del pipeline SDD. Usala cuando recibas una idea o feature request y debas convertirla en requisitos claros, user stories y criterios de aceptacion testeables, antes de planificar arquitectura.
---

# Como escribir un spec.md de calidad

Un buen `spec.md` describe **el QUE y el PORQUE**, nunca el COMO. La arquitectura
se decide en la Fase 2 (PLAN). Si te encuentras escribiendo nombres de clases,
endpoints o librerias, te saliste de fase.

> Mentoria: el spec es el contrato entre la intencion del usuario y el codigo.
> Si el spec es ambiguo, el bug ya nacio aqui. Invierte tiempo en precisarlo.

## Donde vive

```
specs/NNN-slug/spec.md
```

`NNN` es un correlativo de 3 digitos (`001`, `002`, ...) y `slug` describe la
feature en kebab-case (ej: `001-user-login`). Usa la plantilla en
`specs/000-template/spec.md` como punto de partida.

## Estructura recomendada

```markdown
# Spec: <titulo de la feature>

## Contexto / Problema
Que problema resolvemos y para quien. El PORQUE.

## Objetivos (Goals)
- Resultado medible 1
- Resultado medible 2

## Fuera de alcance (Non-Goals)
- Lo que explicitamente NO haremos en esta iteracion

## User Stories
- US-1: Como <rol>, quiero <accion>, para <beneficio>.
- US-2: ...

## Criterios de Aceptacion
Para cada user story, condiciones verificables (Given/When/Then).

## Reglas de Negocio
Invariantes y validaciones que deben cumplirse siempre.

## Supuestos y Dependencias
Lo que asumimos cierto y de que dependemos.

## Preguntas Abiertas
Ambiguedades sin resolver (bloquean el gate de fase).
```

## User stories accionables

Patron: **Como `<rol>`, quiero `<accion>`, para `<beneficio>`.**

- Mal: "El sistema debe ser rapido."
- Bien: "Como cajero, quiero buscar un producto por codigo de barras, para
  cobrarlo en menos de 2 segundos."

Cada story debe ser independiente, pequeña y entregar valor por si sola.

## Criterios de aceptacion testeables (Given/When/Then)

Un criterio sirve solo si puedes escribir un test a partir de el.

```gherkin
Escenario: Login con credenciales validas
  Dado un usuario registrado con email "ana@mail.com"
  Cuando ingresa su email y contraseña correctos
  Entonces accede al dashboard
  Y se crea una sesion valida por 24 horas

Escenario: Login con contraseña incorrecta
  Dado un usuario registrado
  Cuando ingresa una contraseña incorrecta 3 veces seguidas
  Entonces la cuenta se bloquea por 15 minutos
  Y se muestra el mensaje "Demasiados intentos"
```

Checklist de un buen criterio:
- Es observable (puedes verificar el resultado desde fuera).
- Cubre el camino feliz Y los bordes (errores, limites, vacios).
- No menciona implementacion (ni tablas, ni funciones, ni HTTP).

## Scope vs No-Scope

Definir lo que NO haras es tan importante como lo que haras. Evita el
scope-creep y deja claro el limite de la iteracion.

| Hacer ahora | No hacer ahora (futuro) |
|---|---|
| Login con email/password | Login social (Google, GitHub) |
| Bloqueo por intentos fallidos | Autenticacion de dos factores (2FA) |

## Gate de fase (SPECIFY -> PLAN)

No avances a `/plan` hasta que:
1. Existe `specs/NNN-slug/spec.md`.
2. Toda user story tiene al menos un criterio de aceptacion testeable.
3. La seccion "Preguntas Abiertas" esta vacia o sus respuestas estan acordadas.
4. Scope y Non-Goals estan explicitos.

Cuando cierres el spec, registra las decisiones clave con `/remember` para que
`memory-keeper` las persista en `.engram`.
