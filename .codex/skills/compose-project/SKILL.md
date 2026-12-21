---
name: compose-project
description: >-
  Inspect or change Compose module placement, Gradle wiring, version catalog entries, source sets and build checks. Use for Android or multiplatform build issues affecting Compose code.
---

# Compose project

Apply the [working agreement](../compose/SKILL.md#working-agreement). Inspect `settings.gradle.kts`, the affected `build.gradle.kts` files and `gradle/libs.versions.toml`. A screen or component usually fits the current project without any build change.

## Resolve the destination

- Period Tracker uses `:app` for Android Compose, Material 3, lifecycle collection, Koin and typed Navigation Compose. Kotlin sources live under `app/src/main/java/` and resources under `app/src/main/res/`. Shared UI belongs in the existing app design system.
- `:core-domain` is Kotlin/JVM. `:core-data`, `:core-database` and `:core-datastore` are Android libraries. Follow [existing data responsibilities](../compose-data/SKILL.md). Keep the app as the composition root. Do not introduce Compose dependencies into domain or persistence modules.
- Inspect the package statement, namespace, source set and import at the call site. A folder name alone cannot establish a Kotlin package or a Gradle module.
- For Compose Multiplatform, inspect the declared targets, source-set hierarchy, plugins and dependencies of the receiving build. Use [Compose platform](../compose-platform/SKILL.md) for code placement. Keep current Android-only projects Android-only.

## Resolve a build issue

1. Identify the failing task, module, source set and earliest relevant diagnostic. Check whether the symbol already exists, is generated, needs the right import, or belongs in another source set.
2. Reuse configured plugins, aliases and the Compose BOM where applicable. Check APIs against the installed versions. Keep dependency direction and visibility consistent with neighboring declarations.
3. Do not add dependencies, upgrade versions, create modules, install tooling or change CI to make a snippet work. If the request genuinely requires a project change, describe the affected files, constraints and behavior and follow the repository's approval rules.

## Verification

Inspect the actual diff and follow [the shared verification steps](../compose/SKILL.md#verification). For Period Tracker app code, use the wrapper from the repository root.

```sh
./gradlew :app:compileDebugKotlin :app:lintDebug
```

For affected Android library code, use the corresponding module's debug compilation and lint tasks. For `:core-domain` use `:core-domain:compileKotlin`. For multiplatform changes, discover the actual metadata, target compilation and static analysis tasks in the receiving project. Report unavailable toolchains and targets.

Use targeted compilation and static analysis. Avoid aggregate tasks such as `build`, `check` and `allTests` that can execute automated tests. Distinguish failures in existing code from diagnostics caused by the change. Leave unrelated issues untouched.
