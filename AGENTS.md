# Agent instructions

## Source of truth

- Treat `docs/requirements.md` as the implementation baseline.
- Treat the files under `docs/features` as independently deliverable vertical
  slices. Do not implement the whole app in one change.

## Feature workflow

1. Select one feature file and inspect its requirements and tasks.
2. Before work starts, change `Agent status: Unassigned` to
   `Agent status: In progress (<agent-or-session>)`.
3. Mark each task `[~]` while actively working on it and `[x]` when verified.
   Return incomplete tasks to `[ ]` and explain the blocker below the task.
4. Update the selected feature's requirements and tasks when acceptance
   behavior changes; update `docs/requirements.md` and every affected feature
   file when behavior is shared. Keep feature files focused on specifications
   and task tracking; do not add implementation notes unless requested.
5. After implementation, run the smallest relevant JVM build or test command.
6. Set the status to `Agent status: Complete (<agent-or-session>)` only when
   the feature’s acceptance behavior is verified.

## Handling discoveries and new requirements

- Feature specifications are living documents. If implementation or testing
  reveals a missing clarification, update the current feature’s EARS
  requirements and tasks, then run another implementation/test iteration.
- If a discovery changes behavior shared by multiple features, update
  `docs/requirements.md` first and then update every affected feature file.
- If a discovery is a bug or an incomplete acceptance condition, fix the
  existing feature and keep its number.
- If a request adds a distinct, independently deliverable capability, create
  the next unused file under `docs/features` (for example
  `10-export-backup.md`). Never renumber existing features.
- A new feature may depend on earlier features; state that dependency in its
  description and tasks.
- If a completed feature needs new behavior later, prefer a new follow-up
  feature. Reopen the old feature only when the original acceptance criteria
  were wrong or incomplete.
- Update requirements and feature tasks before implementation when the change
  is known. Do not silently change behavior only in code.

## Engineering rules

- Store money only as integer euro cents in `Long`; format euros only at the UI
  edge. Never use `Float` or `Double` for money.
- Keep Canvas drawing, pure domain math, and Room/repository access separate.
- Write clean, clear, concise code that a maintainer can understand months
  later without needing the original implementation context.
- Reuse existing Android, Kotlin, and project patterns instead of inventing
  custom abstractions or replacing standard library/framework behavior.
- Document public or non-obvious behavior briefly and explain decisions rather
  than narrating obvious code. Add concise KDoc to public Kotlin classes,
  interfaces, and non-obvious APIs. Keep documentation accurate as behavior
  changes.
- Put Kotlin API and implementation documentation in KDoc rather than
  duplicating implementation details in feature specifications. Update
  requirements and affected feature files when acceptance behavior changes.
- Prefer existing dependencies and the version catalog. Ask before adding a
  new library.
- Do not add network code, cloud SDKs, accounts, analytics, ads, bank APIs, or
  monetization.
- Never hard-delete a category referenced by a transaction.
- Sealed bottles and their transactions are read-only.
- Add unit tests for pure bottle math and edge cases.
- Do not add emulator- or device-based automated tests. Verify UI behavior
  manually using the agreed feature checklist.
- Use local JVM tests for business rules, repositories, and in-memory Room
  persistence. Test our integration with libraries, not third-party internals.
- Keep user-facing text in Android string resources.
- Do not overwrite unrelated working-tree changes.

## Change hygiene

- Make small, focused changes tied to one feature file.
- Use clear names and existing project conventions.
- Explain non-obvious Canvas geometry briefly in code comments.
- Report changed behavior and validation in the handoff.