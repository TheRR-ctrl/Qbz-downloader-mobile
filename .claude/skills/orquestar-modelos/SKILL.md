---
name: orquestar-modelos
description: Configura Claude Code para orquestar modelos y que el límite de uso rinda más. Opus planea y resuelve lo difícil, Sonnet escribe el código, Haiku explora y lee el proyecto. Úsalo cuando el usuario diga "orquestar modelos", "Opus se me acaba rápido", "ahorrar límite de uso", "crear subagentes con Sonnet y Haiku" o "equipo de agentes".
---

# Orquestar modelos en Claude Code

Idea: Opus, Sonnet y Haiku no gastan el límite igual. Usar Opus para todo lo agota
rápido. Se reparte así:

| Modelo | Rol | Hace |
|--------|-----|------|
| Opus   | Planea | Razona, resuelve lo difícil, arma el plan |
| Sonnet | Escribe | Implementa el código (agente `implementer`) |
| Haiku  | Lee | Explora y lee el proyecto (agente `Explore`) |

## Paso 1: crear el equipo (una sola vez)

1. Abrir Claude Code en el proyecto (`claude`), con Opus como modelo de la sesión.
2. Crear estos dos archivos (o pedirle a Opus que los cree).

`.claude/agents/implementer.md`
```markdown
---
name: implementer
description: Escribe y modifica código siguiendo el plan dado.
model: sonnet
---
Implementa exactamente el plan recibido. Cambios mínimos, sin refactors no pedidos.
Al terminar, resume qué archivos tocaste.
```

`.claude/agents/explore.md`
```markdown
---
name: Explore
description: Lee y explora el proyecto para responder preguntas sobre el código.
model: haiku
tools: Read, Grep, Glob
---
Explora el código, solo lectura. Devuelve rutas y hallazgos concretos y breves.
```

Mensaje equivalente para pegar en Claude Code:
> Créame dos agentes: uno con Sonnet que escriba el código y otro con Haiku que lea el proyecto.

**OJO:** el agente de lectura debe llamarse exactamente `Explore` con `model: haiku`.
Así sobrescribe el `Explore` de fábrica y toda exploración corre en Haiku.

## Paso 2: trabajar normal

1. **Opus planea:** "hazme el plan de X". Opus delega la lectura a Explore (Haiku).
2. **Sonnet escribe:** pedir "impleméntalo" y Opus delega en `implementer` (Sonnet).
3. **Revisar:** Opus revisa el resultado (¿hay que revisar algo?) y corrige solo lo difícil.

## Paso 3: hacerlo permanente

Para que Opus delegue siempre, agrega esto al `CLAUDE.md` del proyecto
(o a `~/.claude/CLAUDE.md` para todos los proyectos), sin duplicarlo si ya existe:

```
Planea y razona tú. Delega la escritura de código al agente `implementer`
y la exploración al agente `Explore`.
```

Los agentes pueden vivir en `~/.claude/agents/` para que valgan en todos los proyectos.
Deja Opus como modelo de la sesión con `/model` o `"model": "opus"` en `.claude/settings.json`.

## Resultado esperado

Sesiones más largas con calidad Opus en las decisiones, sin agotar el límite de
5 horas. Verificar con `/agents` que ambos agentes aparecen con su modelo.

## Al ejecutar esta skill

- Revisa si `.claude/agents/` ya existe y no sobrescribas agentes del usuario sin avisar.
- Pregunta si los agentes y el `CLAUDE.md` van al proyecto o a `~/.claude` (global).
- Crea los dos archivos, añade la regla del Paso 3, confirma con `/agents` y explica el flujo en pocas líneas.
