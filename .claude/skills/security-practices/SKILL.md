---
name: security-practices
description: Practicas de seguridad para una API Node + SPA React - validacion de input, OWASP Top 10 aterrizado, secretos, authn/authz, rate limiting y cabeceras. Usala en la Fase 5 (VERIFY) al revisar el diff por seguridad, y en la Fase 2 (PLAN) al decidir autenticacion, autorizacion y manejo de secretos.
---

# Seguridad: el atacante no respeta tu camino feliz

La regla mental: **todo input es hostil hasta que lo validas, y toda accion necesita
preguntarse "¿este usuario PUEDE hacer esto sobre ESTE recurso?"**. La mayoria de las
brechas no son criptografia rota; son una validacion ausente o un `ownership` no comprobado.

> Mentoria: la seguridad no es una fase al final, es una propiedad de cada caso de uso.
> Un endpoint que confia en el cliente ya esta roto, aunque hoy nadie lo explote.

## 1. Valida el input en el borde con `zod`

Nunca dejes que datos sin tipar entren al dominio. Valida en el adapter (controller),
antes de llamar al caso de uso.

```ts
import { z } from "zod";

const CreateUserBody = z.object({
  email: z.string().email(),
  age: z.number().int().min(0).max(120),
});

export function createUserController(req: Request, res: Response) {
  const parsed = CreateUserBody.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: { code: "INVALID_BODY", message: "Datos invalidos" } });
  }
  // parsed.data ya es de tipo seguro y confiable
}
```

## 2. OWASP Top 10, aterrizado a Node + React

- **Injection (SQL/NoSQL):** usa Prisma con queries parametrizadas; **nunca** concatenes
  input en `$queryRawUnsafe`. Si necesitas SQL crudo, usa `Prisma.sql` con placeholders.
- **XSS (en React):** React escapa por defecto. El peligro real es `dangerouslySetInnerHTML`
  y meter URLs sin validar en `href` (`javascript:`). Sanitiza HTML de terceros (DOMPurify).
- **Broken access control / IDOR:** el caso mas comun. Comprueba **ownership** en cada caso
  de uso, no solo que el usuario este logueado (ver punto 4).
- **CSRF:** si usas cookies de sesion, exige `SameSite=Lax/Strict` + token CSRF en mutaciones.
  Con `Authorization: Bearer` (token en header, no cookie) el CSRF clasico no aplica.
- **Security misconfiguration:** desactiva `x-powered-by`, define CORS con allowlist explicita.

## 3. Secretos: fuera del repo y fuera del cliente

```ts
// Mal: secreto hardcodeado, viaja al bundle si esta en el front
const apiKey = "sk_live_abc123";

// Bien: solo en el servidor, leido de entorno
const apiKey = process.env.STRIPE_SECRET_KEY;
if (!apiKey) throw new Error("Falta STRIPE_SECRET_KEY");
```

- En la **SPA React**, recuerda: **todo lo que llega al bundle es publico**. Las variables
  `VITE_*` se incrustan en el build; jamas pongas ahi un secreto. Los secretos viven solo en
  el backend Node.
- `.env` siempre en `.gitignore`; provee un `.env.example` sin valores reales.

## 4. Authentication vs Authorization (no las confundas)

- **Authn** (¿quien eres?): sesion o JWT. Verifica el token en un middleware y adjunta
  `req.userId`.
- **Authz** (¿que puedes hacer?): se comprueba **por recurso**, dentro del caso de uso.

```ts
// El error clasico (IDOR): autentica pero no autoriza el recurso concreto
async function getDocument(userId: string, docId: string): Promise<Document> {
  const doc = await repo.findById(docId);
  if (!doc) throw new NotFoundError();
  if (doc.ownerId !== userId) throw new ForbiddenError(); // <- ESTA linea es la seguridad
  return doc;
}
```

> Estar logueado no te da derecho sobre *todos* los recursos. Comprueba el `ownerId`
> (o el rol/permiso) en cada operacion sensible.

## 5. Rate limiting y cabeceras

- Limita intentos en endpoints sensibles (login, signup) con `express-rate-limit`.
- Aplica cabeceras seguras con `helmet` (CSP, HSTS, `X-Content-Type-Options`).
- Devuelve `401` (no autenticado) y `403` (autenticado sin permiso) de forma consistente.

## Señales de alarma (smells)

- Concatenar input en una query o usar `$queryRawUnsafe` con interpolacion.
- Un endpoint que confia en una validacion hecha solo en el cliente.
- Un secreto en una variable `VITE_*`, en el bundle o en el repo.
- Un caso de uso que comprueba "esta logueado" pero no "es dueño del recurso".
- Mensajes de error que filtran detalles internos (stack traces, nombres de tablas).

## Checklist de revision (para code-reviewer)

- Todo body/query/param validado con `zod` antes de tocar el dominio.
- Cero SQL crudo con interpolacion; Prisma parametrizado.
- Sin secretos en el repo ni en el bundle del cliente.
- Cada operacion sensible comprueba ownership/rol, no solo authn.
- CORS con allowlist, `helmet` activo, rate limit en endpoints de auth.
- Errores sin filtrar internals; `401` vs `403` correctos.

Antes de implementar, pide `/recall` a `memory-keeper` para revisar vulnerabilidades ya
detectadas en `.engram/lessons/`. Tras la revision, registra con `/remember` cada patron de
defecto encontrado, para que el equipo no lo repita.
