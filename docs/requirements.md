# Bottled Requirements

Status: Draft baseline for implementation

## Product goal

Bottled is a private, offline Android budgeting app that turns one calendar
month of spending into a visual bottle. The user sees the month’s available
capacity, colored category layers, and remaining air at a glance. Sealed
bottles form a read-only shelf of monthly history.

## Decisions

- v1 is 100% offline. It has no accounts, backend, cloud sync, analytics,
  ads, bank connections, or in-app purchases.
- v1 uses euros and integer cents (`Long`) for all money calculations.
- A fresh installation starts with no categories and uses a short first-launch
  setup flow to create the first bottle and enter its capacity.
- A new month copies the previous bottle’s capacity; the user may edit it.
- Only one bottle may be open. A new month is blocked until the previous open
  bottle is sealed.
- At the first launch in a new month, show a short confirmation window.
  Confirming seals the previous bottle with an animation and places it on the
  shelf. Waiting leaves it editable and keeps the new month blocked.
- Purge is available only for the current unsealed bottle. After explicit
  confirmation and a short hammer-smash animation, the bottle, its
  transactions, and its capacity are permanently deleted; a replacement
  bottle is created.
- Capacity may increase or decrease during an open month. Overflow status is
  derived live from spending versus capacity, so increasing capacity can heal
  a crack.
- Transactions are positive expenses only. Extra money is represented by a
  capacity adjustment; refunds and negative transactions are out of scope.
- Categories can be archived and restored. Archived categories are hidden from
  new-transaction pickers but remain visible in historical totals.
- Recoloring a category updates all bottles that use that category.
- Language follows the device locale, supports English and German resources,
  and falls back to English.
- Sealed bottles and their transactions are retained indefinitely on-device.
- The shelf groups sealed bottles by calendar year and orders years and months
  newest first.
- If the app is reopened after skipped months or years and the last bottle was
  sealed, it creates only a bottle for the current year-month; skipped months
  remain absent.
- If an older bottle is still unsealed when the app is reopened, the user must
  seal or purge it before the current bottle can be created.
- Calendar months, “today,” and transaction date validation use the device’s
  current local timezone.

## Actors

- **User:** owns the device, configures categories and capacity, records
  expenses, seals or purges the open bottle, and views history.
- **Implementation agent:** works one feature at a time and updates that
  feature’s task status while working.

## Functional requirements

### Bottle lifecycle

1. The system shall maintain at most one unsealed bottle.
2. The system shall identify bottles by calendar month (`yearMonth`).
3. When a new calendar month is detected and the prior bottle is unsealed,
   the system shall show a seal confirmation window.
4. When the user confirms, the system shall seal the prior bottle, play the
   sealing animation, and show it on the shelf.
5. When the user waits, the system shall preserve edit access to the prior
   bottle and block the new month from being created.
6. When the user creates a replacement bottle after purge, the system shall
   copy the prior bottle’s capacity only if the user has not supplied a new
   capacity.
7. The system shall allow capacity changes only while a bottle is unsealed.
8. The system shall derive remaining and overflow values from current
   transactions and current capacity.
9. When a sealed bottle is the latest bottle and one or more calendar
   year-months were skipped, the system shall create only the current
   year-month bottle.
10. If an older bottle is unsealed at startup, the system shall block creation
    of the current bottle until the older bottle is sealed or purged.
11. The system shall determine calendar month boundaries using the device’s
    current local timezone.

### Categories

1. The system shall allow a user to create a category with a trimmed,
   non-empty name and a color selected from the curated pastel palette.
2. The system shall allow a user to rename and recolor a category.
3. The curated category palette shall contain 48 colors, and each color shall
   be assigned to no more than one category at a time.
4. When a category is edited, its current color shall remain available to that
   category, while colors assigned to other categories shall not be selectable.
5. Archived categories shall continue to reserve their assigned colors.
6. If no unassigned color remains, the system shall prevent category creation
   and explain that no colors are available.
7. The system shall archive, rather than hard-delete, a category referenced by
   any transaction.
8. The system shall allow an archived category to be restored.
9. The system shall hide archived categories from new-transaction pickers while
   retaining their historical transactions and totals.

### Transactions

1. The system shall allow a user to add a positive expense to exactly one
   unsealed bottle and exactly one non-archived category.
2. The system shall store amount as integer euro cents in a `Long`.
3. The system shall default the date to today in the device’s local timezone
   when today belongs to the open bottle’s month; otherwise it shall default
   to the nearest date within that month. The system shall allow the user to
   select only dates belonging to the open bottle’s month.
4. The system shall allow editing and deleting transactions while the bottle
   is unsealed.
5. The system shall make transactions in sealed bottles read-only.
6. The system shall support an optional note.

### Visualization and navigation

1. The bottle screen shall show the month, header plus action, settings,
   category side labels, proportional colored bands, remaining air, and
   Bottle/Shelf navigation.
2. The bottle screen shall not show total budget text or a bottom add button.
3. When spending exceeds capacity, the bottle shall show a cracked,
   overflowing state with capped foam, drips, crack leak, and puddle.
4. The transactions popup shall be collapsed by default and grouped by
   category.
5. Tapping the bottle, a band, or a side label shall open that popup; tapping
   a band or label shall pre-expand its category.
6. The shelf shall show sealed bottles with month labels and distinct
   in-plus and overspent artwork.
7. Tapping a sealed bottle shall open its transactions popup in read-only mode.
8. The shelf shall group sealed bottles by calendar year.
9. The shelf shall order year groups and bottles within each group newest first.
10. The shelf shall omit months for which no bottle exists.

### Purge and safety

1. The system shall make purge available only for the current unsealed bottle.
2. The system shall explain that purge permanently deletes the bottle and its
   transactions before confirmation.
3. The system shall require an explicit confirmation before purge.
4. The system shall provide no recovery mechanism for purged data in v1.

## Data model

- `MonthlyBottle(id, yearMonth, totalCapacityCents, isSealed, status)`
- `Category(id, name, colorHex, icon, isArchived)`
- `Transaction(id, bottleId, categoryId, amountCents, note, timestamp)`

Derived values must not be persisted: category sums, remaining cents,
overflow cents, and overspent status.

`yearMonth` shall use an unambiguous year-month representation that preserves
the year across storage, sorting, and migrations. Queries for shelf history
shall be indexed or otherwise structured for efficient year/month ordering as
history grows.

## Non-functional requirements

- No `INTERNET` permission or network-capable dependency.
- Bottle drawing and animations target 60 fps on supported devices.
- User-facing text uses Android string resources; no hardcoded UI strings.
- Labels and contrast must make categories understandable without color alone.
- Pure bottle-math functions must have unit tests covering zero, one, many,
  very small, very large, and overflowing values.
- UI features shall be verified manually; emulator- and device-based
  automated tests are not required.
- Automated tests shall run on the local JVM and cover business requirements,
  pure domain calculations, validation, repositories, and in-memory Room
  persistence.
- Persistence tests shall verify our use of Room behavior and constraints; they
  shall not attempt to test third-party library internals.
- Code shall favor straightforward, conventional Kotlin and Compose patterns
  over custom abstractions when an existing platform or project pattern fits.
- Code and documentation shall be concise, clear, and sufficient for a
  maintainer to understand the behavior months after implementation.
- Non-obvious domain rules and Canvas geometry shall be documented briefly;
  comments shall not restate obvious code.

## Explicitly out of scope

Cloud sync, accounts, bank APIs, ads, analytics, multi-currency, negative
transactions, recurring costs, bank CSV import, notifications, Goal Tank,
monetization, and backup export/import are not v1 requirements.

## Requirement notation

Feature files use EARS statements:

- **Ubiquitous:** The system shall ...
- **Event-driven:** When ... the system shall ...
- **State-driven:** While ... the system shall ...
- **Unwanted behavior:** If ... the system shall ...
- **Optional:** Where ... the system shall ...
