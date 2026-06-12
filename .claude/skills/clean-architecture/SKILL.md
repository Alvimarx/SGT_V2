---
name: clean-architecture
description: Patrones de arquitectura limpia y separacion de capas para mantener el dominio independiente de frameworks y detalles de I/O. Usala en la Fase 2 (PLAN) al diseñar la estructura, o en IMPLEMENT cuando organices modulos, decidas donde poner la logica de negocio, o necesites desacoplar UI/DB del dominio (ejemplo en TS/React).
---

# Arquitectura limpia: separa el dominio de los detalles

La idea central: **la logica de negocio no debe saber nada de React, HTTP ni la
base de datos**. Las dependencias apuntan siempre hacia adentro, al dominio.

> Mentoria: si para cambiar de REST a GraphQL tienes que tocar tus reglas de
> negocio, las capas estan mezcladas. El framework es un detalle reemplazable;
> el dominio es el activo que proteges.

## Las capas (de adentro hacia afuera)

```
+-------------------------------------------------------+
|  Frameworks & Drivers (React, fetch, DB, axios)       |  <- detalles
|  +-------------------------------------------------+  |
|  |  Adapters (repos, gateways, controllers, hooks) |  |
|  |  +-------------------------------------------+  |  |
|  |  |  Use Cases / Application (orquestacion)   |  |  |
|  |  |  +-------------------------------------+  |  |  |
|  |  |  |  Domain (entidades, reglas puras)   |  |  |  |  <- nucleo
|  |  |  +-------------------------------------+  |  |  |
|  |  +-------------------------------------------+  |  |
|  +-------------------------------------------------+  |
+-------------------------------------------------------+
```

**Regla de dependencia**: las flechas de importacion apuntan hacia adentro.
El dominio NO importa nada de las capas externas. Las capas externas dependen
del dominio mediante **interfaces** (puertos) definidas en el interior.

## Layout sugerido (TS/React)

```
src/
  domain/                # entidades + reglas puras, cero dependencias externas
    user.ts
    ports/
      user-repository.ts # interfaz (puerto), definida por el dominio
  application/           # casos de uso que orquestan el dominio
    register-user.ts
  infrastructure/        # implementaciones concretas (adapters)
    http-user-repository.ts
  ui/                    # React: componentes + hooks
    RegisterForm.tsx
    useRegisterUser.ts
```

## Ejemplo TS/React

### 1. Dominio (puro, testeable sin mocks de framework)

```ts
// src/domain/user.ts
export interface User {
  readonly id: string;
  readonly email: string;
}

export function isValidEmail(email: string): boolean {
  return /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email);
}
```

```ts
// src/domain/ports/user-repository.ts
import type { User } from "../user";

// El dominio define QUE necesita, no COMO se cumple.
export interface UserRepository {
  save(user: User): Promise<void>;
  findByEmail(email: string): Promise<User | null>;
}
```

### 2. Caso de uso (orquesta, no conoce HTTP ni React)

```ts
// src/application/register-user.ts
import { isValidEmail, type User } from "../domain/user";
import type { UserRepository } from "../domain/ports/user-repository";

export class EmailInvalidError extends Error {}
export class EmailTakenError extends Error {}

export function makeRegisterUser(repo: UserRepository) {
  return async function registerUser(email: string): Promise<User> {
    if (!isValidEmail(email)) throw new EmailInvalidError(email);
    if (await repo.findByEmail(email)) throw new EmailTakenError(email);

    const user: User = { id: crypto.randomUUID(), email };
    await repo.save(user);
    return user;
  };
}
```

### 3. Infraestructura (adapter concreto, implementa el puerto)

```ts
// src/infrastructure/http-user-repository.ts
import type { User } from "../domain/user";
import type { UserRepository } from "../domain/ports/user-repository";

export class HttpUserRepository implements UserRepository {
  async save(user: User): Promise<void> {
    await fetch("/api/users", { method: "POST", body: JSON.stringify(user) });
  }
  async findByEmail(email: string): Promise<User | null> {
    const res = await fetch(`/api/users?email=${encodeURIComponent(email)}`);
    return res.ok ? ((await res.json()) as User) : null;
  }
}
```

### 4. UI (React solo cablea; la regla vive en el caso de uso)

```tsx
// src/ui/useRegisterUser.ts
import { useState } from "react";
import { makeRegisterUser, EmailTakenError } from "../application/register-user";
import { HttpUserRepository } from "../infrastructure/http-user-repository";

const registerUser = makeRegisterUser(new HttpUserRepository());

export function useRegisterUser() {
  const [error, setError] = useState<string | null>(null);
  async function submit(email: string) {
    try {
      await registerUser(email);
      setError(null);
    } catch (e) {
      setError(e instanceof EmailTakenError ? "Email ya registrado" : "Error");
    }
  }
  return { submit, error };
}
```

## Beneficios concretos

- **Tests rapidos**: el dominio y los casos de uso se prueban sin red ni DOM;
  inyectas un `UserRepository` falso en memoria.
- **Reemplazo de detalles**: cambiar `fetch` por axios o REST por GraphQL solo
  toca `infrastructure/`.
- **Lectura clara**: la regla de negocio se lee en un solo lugar.

## Señales de alarma (smells)

- Un componente React que valida reglas de negocio en el `onClick`.
- El dominio importando `react`, `axios` o el cliente de la DB.
- Casos de uso que arman JSX o construyen URLs.

Cuando definas estas fronteras en PLAN, registra el PORQUE con `/remember`.
