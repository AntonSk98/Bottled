# Bottled Requirements

Status: Draft baseline for implementation

## Product goal

Bottled is a private, offline Android budgeting app that turns one calendar
month of spending into a visual bottle. The user sees the month’s available
capacity, colored category layers, and remaining air at a glance. Bottles form a
monthly shelf, with sealed bottles remaining read-only.

## Decisions

- v1 is 100% offline. It has no accounts, backend, cloud sync, analytics,
  ads, bank connections, or in-app purchases.
- v1 uses euros and integer cents (`Long`) for all money calculations.
- Budget and expense inputs accept `.` or `,` as the decimal separator in every
  locale, and also accept the locale's decimal separator. Inputs do not accept
  thousands grouping; a single `.` or `,` always indicates decimals.
- A fresh installation starts with no categories and uses a short first-launch
  setup flow to create the first bottle and enter its capacity.
- Before setup, a fresh installation shows an animated, offline introduction
  to the app. Existing installations do not see it. Completing it is remembered
  independently of bottle data.
- If setup encounters an existing bottle for the current month, it selects
  that bottle instead of creating a duplicate. Storage failures are reported.
- A replacement bottle created after manual sealing copies the previous
  bottle’s capacity; the user may edit it.
- Multiple bottles may be unsealed at once, but there may be only one bottle
  for each year-month.
- Calendar month changes do not automatically seal a bottle, create another
  bottle, or show a reminder.
- The user may manually seal the selected open bottle from the settings menu
  after confirming. Sealing makes it read-only and keeps it selected. If no
  bottle exists for the current local month, the app creates an open bottle for
  that month without navigating to it. Shelf integration is specified in
  feature 08.
- The bottle header month/year picker selects an existing bottle for that
  month. If none exists, it asks for confirmation before creating and selecting
  an empty bottle with the selected bottle's capacity. Canceling leaves the
  original bottle and transactions unchanged.
- A sealed bottle can be manually unsealed without losing its transactions.
  Unsealed bottles are editable, and multiple bottles may be unsealed at once.
- A selected sealed bottle hides the add-expense action. It displays a cork if
  within capacity, or a black wrap instead of a cork if overflowing.
  Successful sealing and unsealing animate the cork or wrap into or out of
  place without changing the bottle's selected month.
- The settings menu offers to break the selected bottle, whether open or
  sealed. After explicit confirmation and a short, minimalistic animation of a
  hammer striking the bottle and glass fragments falling, the bottle, its
  transactions, and its capacity are permanently deleted. The app selects the
  current month's bottle if available, otherwise the newest unsealed bottle,
  or the newest sealed bottle if none are unsealed. If no bottles remain, it shows setup.
  The broken bottle must not reappear during this transition. The app does not
  create a replacement.
- Capacity may increase or decrease during an open month. Overflow status is
  derived live from spending versus capacity, so increasing capacity can heal
  a crack.
- Transactions are positive expenses only. Extra money is represented by a
  capacity adjustment; refunds and negative transactions are out of scope.
- Categories can be archived and restored. Archived categories are hidden from
  new-transaction pickers but remain visible in historical totals.
- Archived categories cannot be edited until restored. They can be permanently
  deleted only when no transactions reference them; otherwise the app lists the
  bottles containing those transactions.
- Recoloring a category updates all bottles that use that category.
- Language follows the device locale, supports English and German resources,
  falls back to English, and updates locale-sensitive text and formatting when
  the device locale changes while the app is open.
- The app uses a light mint-green interface palette while preserving
  user-selected category colors and the bottle's hand-drawn artwork.
- The interface uses restrained, sophisticated styling and motion around the
  illustrated bottle, adapting its layout to screen size and text scaling.
- The app launcher shall use a distinct Bottled icon based on its illustrated
  bottle and mint-light visual identity.
- Sealed bottles and their transactions remain on-device until the user
  explicitly breaks that bottle.
- The shelf displays sealed and unsealed bottles, groups them by calendar year,
  and orders years and months newest first. Each bottle retains the visual state
  shown on its bottle screen, including active/sealed and within-capacity/
  overflowing states. Selecting a shelf bottle navigates to its bottle screen
  without opening the transactions popup.
- Calendar months, “today,” and transaction date validation use the device’s
  current local timezone.

## Actors

- **User:** owns the device, configures categories and capacity, records
  expenses, seals or purges the open bottle, and views history.
- **Implementation agent:** works one feature at a time and updates that
  feature’s task status while working.

## Functional requirements

### Bottle lifecycle

1. The system shall allow multiple unsealed bottles while allowing at most
   one bottle for each year-month.
2. The system shall identify bottles by calendar month (`yearMonth`).
3. Calendar month changes shall not automatically seal a bottle, create a
   bottle, or show a reminder.
4. When the user chooses to seal a bottle from the settings menu, the system
   shall ask for confirmation before sealing it.
5. When the user confirms sealing, the system shall seal the selected bottle,
   make it read-only, and keep it selected. If no bottle exists for the current
   local month, it shall create a new open bottle for that month using the
   sealed bottle's capacity without navigating to it.
6. When the user selects an existing sealed bottle and chooses to unseal it,
   the system shall preserve its transactions and allow edits.
7. When the user breaks a bottle, the system shall not create a replacement.
8. The system shall allow capacity changes only while a bottle is unsealed.
9. The system shall derive remaining and overflow values from the selected
   bottle's transactions and current capacity.
10. When the user cancels sealing, the system shall leave the selected bottle
    unsealed without creating a replacement bottle.
11. The system shall determine calendar month boundaries using the device’s
    current local timezone.
12. The first-launch setup screen shall show its title and budget input without
    a descriptive subtitle.

### Categories

1. The system shall allow a user to create a category with a trimmed,
   non-empty name and a color selected from the curated category palette.
2. The system shall allow a user to rename and recolor an active category.
3. The curated category palette shall contain 30 visually distinct colors,
   with a CIE76 color difference of at least 25 between every pair, and each
   color shall be assigned to no more than one category at a time.
4. When a category is edited, its current color shall remain available to that
   category, while colors assigned to other categories shall not be selectable.
5. Archived categories shall continue to reserve their assigned colors.
6. If no unassigned color remains, the system shall prevent category creation
   and explain that no colors are available.
7. When the user archives a category, the system shall preserve its
   transactions. The system shall never delete a referenced category.
8. The system shall allow an archived category to be restored.
9. The system shall hide archived categories from new-transaction pickers while
   retaining their historical transactions and totals.
10. When editing a transaction, the system shall allow its existing archived
    category to remain assigned, but shall not allow assigning another archived
    category.
11. While a category is archived, the system shall prevent editing its name
    and color until it is restored.
12. When the user requests permanent deletion of an archived category, the
    system shall require confirmation before deleting an unreferenced category.
13. If transactions reference the archived category, the system shall not
    delete it and shall list every containing bottle, including sealed bottles,
    and explain that transactions must be recategorized first. Sealed bottles
    must be unsealed before their transactions can be changed.
14. The category management screen shall not display a descriptive subtitle.
    When a color is selected, tapping its chip shall open the color picker
    without a separate change-color action.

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
6. The system shall require a non-empty, trimmed transaction title for new and
   edited transactions. Existing transactions without a title shall remain
   visible and shall require a title when edited.
7. The transaction form shall present the title before the amount and open
   without focusing an input or showing the keyboard. It shall keep its save
   and cancel actions accessible when the keyboard is open.
8. The transaction form shall scroll as one surface, without a separate
   category-list scroll area.
9. When no active categories are available in the add-transaction form, the
   system shall provide a rounded plus action to category management and retain
   the draft when the user returns. If no category is selected when an active
   category becomes available, it shall select the first active category.

### Visualization and navigation

1. The bottle screen shall show the selected bottle's month and year, a settings
   menu, the proportional bottle illustration, and Bottle/Shelf bottom
   navigation. It shall show the header add action only for an unsealed bottle.
   The month and year shall remain visible on narrow screens.
2. The bottle screen shall show only categories with transactions in the open
   bottle, with each category's name and euro total beside the bottle.
3. The bottle screen shall show proportional colored bands and remaining money
   as labeled air above the liquid.
4. The bottle illustration and category labels shall adapt to available screen
   width while keeping labels legible, with the bottle centered and labels to
   its right as in the visual reference.
5. The bottle screen shall not show total budget text, a separate expenses
   block beneath the bottle, or a bottom add button.
6. When the user taps the header add action, the system shall open the
   title-first add-transaction form.
7. When the user opens the settings menu, the system shall provide access to
   category management with a category icon.
8. When spending exceeds capacity, the bottle shall show a cracked,
   overflowing state with capped foam, drips, crack leak, and puddle.
9. The transactions popup shall be collapsed by default and grouped by
   category. Each category row shall show an expansion indicator that changes
   with its state and provide an accessible expand or collapse action.
10. Tapping the bottle, including any band, shall open that popup with all
    categories collapsed. Side labels shall not open the popup.
11. The shelf shall show sealed and unsealed bottles with month labels and the
    same active/sealed and within-capacity/overflowing visual states as the
    bottle screen.
12. Tapping a shelf bottle shall navigate to the bottle screen with that bottle
   selected, without opening the transactions popup.
13. The shelf shall group bottles by calendar year.
14. The shelf shall order year groups and bottles within each group newest first.
15. The shelf shall omit months for which no bottle exists.
16. The app shall use its mint-green light appearance regardless of the
    device's dark-mode or dynamic-color settings.
17. When the user swipes an open bottle's transaction right, the popup shall
    reveal an edit icon; swiping left shall reveal a delete icon. Tapping the
    edit icon shall open the editor, and tapping delete shall request
    confirmation. Tapping the transaction itself shall not open the editor.
18. When system Back is invoked from a top-level screen other than Bottle, the
    system shall navigate to Bottle. When system Back is invoked on Bottle,
    the system shall close the app immediately.
19. When the user taps the bottle month and year, the system shall open a
    month/year picker. It shall select an existing bottle for the chosen month;
    if none exists, it shall ask for explicit confirmation before creating an
    empty bottle for that month with the selected bottle's capacity. If the
    user cancels, the system shall leave the selected bottle unchanged and
    create no bottle.
20. The shelf shall label an unsealed bottle as active rather than open.
21. The bottle, shelf, category-management, and transaction surfaces shall use
    a cohesive, sophisticated mint-light visual style with clear hierarchy,
    deliberate spacing, restrained motion, and polished controls while
    preserving the hand-drawn cartoon bottle artwork.
22. The shelf shall adapt its number of columns to the available width and
    text size, keeping bottle labels readable without horizontal scrolling.
23. The bottle's remaining amount shall be visually prominent. Expense labels
    shall show a category-color circle, name, and amount without marks or
    connector lines extending from the bottle.

### Purge and safety

1. The system shall offer breaking the selected bottle, whether unsealed or
   sealed, from the settings menu.
2. The system shall explain that purge permanently deletes the bottle and its
   transactions before confirmation.
3. The system shall require an explicit confirmation before purge.
4. The system shall provide no recovery mechanism for purged data in v1.
5. When purge is confirmed, the system shall delete only the selected bottle,
   whether sealed or unsealed, and its transactions. If a bottle exists for the
   current local month, the system shall select it; otherwise, it shall select
   the newest unsealed bottle, or the newest sealed bottle if none are
   unsealed. If none remain, it shall show setup. It shall not create a replacement.

## Data model

- `MonthlyBottle(id, yearMonth, totalCapacityCents, isSealed)`
- `Category(id, name, colorHex, icon, isArchived)`
- `Transaction(id, bottleId, categoryId, amountCents, title, timestamp)`; the
  nullable note column stores titles and retains legacy untitled transactions.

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
- Save-action labels use "Save" in English and "Speichern" in German.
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
