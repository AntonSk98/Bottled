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
4. After implementation, run the smallest relevant JVM build or test command.
5. Set the status to `Agent status: Complete (<agent-or-session>)` only when
   the feature’s acceptance behavior is verified.

## Engineering rules

- Store money only as integer euro cents in `Long`; format euros only at the UI
  edge. Never use `Float` or `Double` for money.
- Keep Canvas drawing, pure domain math, and Room/repository access separate.
- Write clean, clear, concise code that a maintainer can understand months
  later without needing the original implementation context.
- Reuse existing Android, Kotlin, and project patterns instead of inventing
  custom abstractions or replacing standard library/framework behavior.
- Document public or non-obvious behavior briefly and explain decisions rather
  than narrating obvious code. Keep documentation accurate as behavior changes.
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