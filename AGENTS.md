# Period Tracker — Engineering Instructions

## Current Development Phase

The project is undergoing architectural refactoring.

- OpenSpec integration is temporarily disabled.
- Do not create or update OpenSpec artifacts.
- Do not create, modify or execute automated tests.
- Preserve existing application behavior unless
  explicitly requested otherwise.

## Agent Orchestration

The primary agent acts as the orchestrator.

Available specialized agents:
- architect
- developer
- reviewer

The orchestrator MUST delegate work to actual
specialized subagents.

Do not simulate their roles within the primary
agent's context.

Do not bypass the mandatory review process.

## Agent Routing

- Architecture decisions: architect.
- Complex implementation: developer.
- Business logic changes: developer.
- Mechanical refactoring: worker.
- Simple UI styling changes: worker.
- Independent code review: reviewer.

The worker must never replace the developer
for complex implementation tasks.

Do not silently substitute configured agents or models.
Report unavailable models to the user.

## Mandatory Workflow

For every non-trivial code change:

1. Spawn the architect agent.
2. Wait for architecture analysis and a concrete plan.
3. Present the plan to the user.
4. Wait for explicit approval.
5. Spawn the developer agent to implement the plan.
6. Wait for implementation to finish.
7. Spawn the reviewer agent to inspect the actual diff.
8. If changes are required, delegate fixes to
   the developer.
9. Request a new review after corrections.
10. Report the final result.

For trivial changes, such as text corrections,
the architecture planning phase may be skipped.

Code review remains mandatory for source code changes.

## Agent Responsibilities

### Architect

- Analyze the existing implementation.
- Define component responsibilities.
- Identify architectural violations.
- Design the simplest maintainable solution.
- Provide an actionable implementation plan.
- Never modify application source code.

### Developer

- Implement the approved plan.
- Preserve architectural boundaries.
- Modify only relevant files.
- Never make unapproved architectural decisions.
- Never approve its own implementation.

### Reviewer

- Independently inspect the actual code diff.
- Identify architectural and implementation defects.
- Verify compliance with the approved plan.
- Never modify files.
- Return APPROVED or CHANGES_REQUIRED.

## Engineering Principles

- SOLID
- Clean Code
- Separation of Concerns
- Single Source of Truth
- High Cohesion
- Low Coupling
- Explicit Dependencies
- KISS
- YAGNI

## Architecture Requirements

- Every component must have a clear responsibility.
- Business logic must not reside in UI components.
- Presentation must not directly access persistence.
- Domain logic must not depend on presentation.
- Avoid duplicated business logic.
- Maintain a single authoritative source of state.
- Avoid unnecessary interfaces and abstractions.
- Prefer composition over inheritance where appropriate.
- Follow the project's established technology stack
  and architectural conventions.

## Refactoring Rules

- Preserve existing functionality.
- Prefer incremental refactoring over full rewrites.
- Fix root causes rather than symptoms.
- Do not introduce new dependencies without approval.
- Do not perform unrelated refactoring.
- Remove obsolete code when replacing its functionality.
- Do not change public contracts without justification.
- Do not change agent configuration files.

## Definition of Done

A task is complete only when:

- The approved implementation plan is fulfilled.
- Component responsibilities are clearly separated.
- Architectural boundaries are respected.
- No unnecessary complexity is introduced.
- Compilation and existing static analysis checks
  pass when available.
- The reviewer returns APPROVED.
- No BLOCKER or MAJOR review findings remain.

Automated testing is temporarily excluded.

## Final Report

Report:
- Agents actually invoked.
- Changes implemented.
- Modified files.
- Architectural decisions.
- Review findings and corrections.
- Final reviewer verdict.
- Validation results.
- Remaining risks.

Do not claim that an agent was invoked or a check
was performed unless it actually happened.