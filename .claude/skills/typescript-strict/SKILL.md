---
name: typescript-strict
description: Buenas practicas de TypeScript en modo estricto - tipado preciso, narrowing, evitar any y modelar estados imposibles fuera del sistema de tipos. Usala en IMPLEMENT al escribir o revisar codigo TS, cuando configures tsconfig, o cuando aparezcan any/casts/non-null assertions que conviene eliminar.
---

# TypeScript estricto: deja que el compilador trabaje por ti

El objetivo del modo estricto es que **estados invalidos sean inexpresables**.
Si un bug puede convertirse en un error de compilacion, ya no es un bug en runtime.

> Mentoria: cada `any` es una grieta por donde se cuela un bug a produccion.
> El tipo no es burocracia; es un test que corre en cada tecla.

## tsconfig base

```jsonc
{
  "compilerOptions": {
    "strict": true,                          // activa el paquete completo
    "noUncheckedIndexedAccess": true,        // arr[i] es T | undefined
    "exactOptionalPropertyTypes": true,      // {a?: T} != {a: T | undefined}
    "noImplicitOverride": true,
    "noFallthroughCasesInSwitch": true,
    "forceConsistentCasingInFileNames": true
  }
}
```

`strict: true` ya incluye `noImplicitAny`, `strictNullChecks`,
`strictFunctionTypes`, entre otros. Empieza por aqui.

## 1. Evita `any`; prefiere `unknown`

`any` desactiva el chequeo. `unknown` te obliga a comprobar antes de usar.

```ts
// Mal: any contagia y silencia errores
function parse(input: any) {
  return input.user.name.toUpperCase(); // explota en runtime si no existe
}

// Bien: unknown + narrowing
function parse(input: unknown): string {
  if (
    typeof input === "object" && input !== null &&
    "name" in input && typeof input.name === "string"
  ) {
    return input.name.toUpperCase();
  }
  throw new Error("Formato invalido");
}
```

## 2. Narrowing: estrecha el tipo antes de usarlo

```ts
type Shape =
  | { kind: "circle"; radius: number }
  | { kind: "square"; side: number };

function area(s: Shape): number {
  switch (s.kind) {
    case "circle": return Math.PI * s.radius ** 2;
    case "square": return s.side ** 2;
    default: return assertNever(s); // error de compilacion si falta un caso
  }
}

function assertNever(x: never): never {
  throw new Error(`Caso no manejado: ${JSON.stringify(x)}`);
}
```

Las **uniones discriminadas** (`kind`) + `assertNever` garantizan exhaustividad:
si añades un `triangle` y olvidas su `case`, el build falla.

## 3. Type guards reutilizables

```ts
interface User { id: string; email: string; }

function isUser(value: unknown): value is User {
  return (
    typeof value === "object" && value !== null &&
    "id" in value && "email" in value
  );
}

const data: unknown = await res.json();
if (isUser(data)) {
  data.email; // aqui ya es User, sin cast
}
```

## 4. Modela estados imposibles fuera del sistema de tipos

```ts
// Mal: combinaciones invalidas posibles (loading + data + error a la vez)
interface State {
  loading: boolean;
  data?: User;
  error?: string;
}

// Bien: union discriminada; cada estado es exclusivo
type State =
  | { status: "idle" }
  | { status: "loading" }
  | { status: "success"; data: User }
  | { status: "error"; message: string };
```

## 5. Inmutabilidad y precision

```ts
const ROLES = ["admin", "editor", "viewer"] as const; // tupla readonly
type Role = (typeof ROLES)[number];                    // "admin" | "editor" | "viewer"

function setRole(user: User, role: Role) { /* ... */ }
setRole(u, "admin");   // ok
setRole(u, "root");    // error de compilacion
```

Usa `readonly` y `ReadonlyArray<T>` en parametros que no debes mutar.

## 6. Evita el `!` (non-null assertion)

```ts
// Mal: prometes que no es null y el compilador te cree (puede explotar)
const el = document.querySelector(".btn")!;

// Bien: comprueba y maneja la ausencia
const el = document.querySelector(".btn");
if (!el) throw new Error("Boton no encontrado");
el.addEventListener("click", onClick);
```

Con `noUncheckedIndexedAccess`, los accesos por indice tambien obligan a chequear:

```ts
const first = items[0]; // tipo: Item | undefined
if (first) use(first);
```

## 7. Genericos con restricciones

```ts
// Preserva el tipo concreto en vez de degradar a any/unknown
function pick<T, K extends keyof T>(obj: T, key: K): T[K] {
  return obj[key];
}

const email = pick(user, "email"); // tipo: string
```

## Checklist de revision

- Cero `any` (usa `unknown` + narrowing o genericos).
- Cero `!` salvo justificacion documentada.
- Uniones discriminadas con `assertNever` para exhaustividad.
- Estados imposibles no representables en los tipos.
- `readonly`/`as const` donde no debe haber mutacion.
- El build pasa con `strict` y `noUncheckedIndexedAccess`.

Si descartas una regla por una razon valida, registrala con `/remember` para que
el equipo no la vuelva a debatir.
