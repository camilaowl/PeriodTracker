# Period Tracker — Engineering Rules

## Primary Objective

Implement exactly what the user requests.

Correctness, preservation of existing behavior,
and adherence to the requested scope take priority
over architectural improvements and code aesthetics.

The existing codebase is not an invitation
for unsolicited refactoring.

## Scope Control

- Treat the user's request as the authoritative scope.
- Make the smallest coherent change that satisfies it.
- Do not implement functionality that was not requested.
- Do not modify unrelated files.
- Do not perform opportunistic refactoring.
- Do not fix unrelated issues.
- Do not anticipate future requirements.
- Do not introduce speculative functionality.

If additional improvements are identified,
report them separately without implementing them.

## Code Preservation

- Preserve existing functionality.
- Preserve existing business rules.
- Preserve existing public contracts.
- Preserve existing UI behavior.
- Preserve existing error handling.
- Preserve user-written code and uncommitted changes.

Do not remove, replace, or disable existing functionality
unless explicitly requested or approved.

Do not delete existing classes, methods, properties,
or files without explicit approval.

Do not assume that code is unused merely because
its purpose is not immediately apparent.

Before proposing removal, inspect its references,
callers, dependencies, and runtime usage.

## Architectural Decisions

- Do not introduce new architectural layers.
- Do not introduce new design patterns without approval.
- Do not introduce unnecessary abstractions.
- Do not introduce new dependencies.
- Do not change component responsibilities
  outside the requested scope.
- Do not change public APIs without approval.

When refactoring is requested, prefer incremental
changes over replacement or rewriting.

## Engineering Principles

Apply SOLID, Clean Code, DRY, KISS, and YAGNI
within the approved scope.

These principles do not authorize additional changes.

Prefer:
- Clear responsibilities.
- Explicit dependencies.
- Simple implementations.
- High cohesion.
- Low coupling.
- A single source of truth.

Do not introduce abstractions solely to satisfy
a design principle or pattern.

## Workflow

For small, clearly defined changes:
- Inspect relevant code.
- Implement the requested change directly.
- Inspect the resulting diff.

For architectural or non-trivial changes:
- Analyze the existing implementation.
- Identify affected components.
- Propose a concrete implementation plan.
- Identify files to create, modify, or delete.
- Explain any intended behavior changes.
- Wait for explicit user approval.

Approval applies only to the presented plan.

If the implementation requires a scope change,
stop and request additional approval.

## Subagents

The primary agent is the implementation agent.

Subagents are optional consultants.

### Architect

Use only when architecture analysis is requested.

The architect may analyze code and propose changes.
It must not modify files.

### Reviewer

Use for independent review of completed changes.

The reviewer must not modify files.

The reviewer must validate changes against the
original user request, not only the implementation plan.

Subagents must not expand the requested scope.

## Validation

Before reporting completion, inspect the actual diff.

Verify that:
- Every change is necessary for the requested task.
- No unrelated functionality was introduced.
- No existing functionality was unintentionally removed.
- No unrelated files were modified.
- No unapproved architectural decisions were made.
- Existing behavior is preserved where required.

Run compilation and static analysis when available.

Do not create, modify, or execute automated tests.

Do not use or modify OpenSpec artifacts.

## Git Safety

- Never discard user changes.
- Never reset or restore files without permission.
- Never commit, push, or merge without permission.

## Definition of Done

The task is complete when the user's explicit
requirements are satisfied.

Do not continue improving the code after that point.

## Final Report

Briefly report:
- Implemented changes.
- Modified files.
- Removed code, if explicitly approved.
- Validation results.
- Known limitations.

Report unrelated observations separately.
Do not implement them.