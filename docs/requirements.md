# Bottled Requirements

## Product goal

Bottled is an offline Android budgeting app that makes monthly spending easy to
understand at a glance. It turns a calendar month’s budget and expenses into a
single visual bottle, with color-coded categories and remaining capacity.

It solves the problem of traditional budget trackers being hard to scan and
disconnecting users from how much spending room remains. Bottles are saved on a
monthly shelf, and sealed months stay read-only.

## Decisions

1. **Platform and privacy:** The app is fully offline and stores data only on
   the device. It does not use accounts, a backend, cloud sync, analytics, ads,
   bank connections, or in-app purchases.

2. **Money handling:** The app uses euros and stores every monetary value as
   integer cents (`Long`). `.` and `,` are always accepted decimal separators,
   even in locales that use the other one. Locale decimal separators are also
   accepted. A single `.` or `,` indicates decimals, and thousands grouping is
   not accepted.

3. **Bottle identity and uniqueness:** One bottle represents one calendar
   month. The app permits multiple unsealed bottles but allows at most one
   bottle for each year-month.

4. **Bottle lifecycle:** Calendar month changes do not automatically seal,
   create, or remind about bottles. The user controls sealing, unsealing,
   switching months, and permanently breaking bottles.

5. **First launch:** A fresh installation starts with no categories and shows
   a short animated introduction. It then starts setup to create the first
   bottle and enter its capacity. Existing installations do not repeat the
   introduction, and introduction completion is remembered independently from
   bottle data.

6. **Setup recovery:** If setup finds an existing bottle for the current month,
   it selects that bottle instead of creating a duplicate. Storage failures
   must be reported.

7. **Month navigation:** The bottle header month/year picker selects an existing
   bottle or asks for confirmation before creating a bottle for a month.
   A new bottle uses the previously selected bottle's capacity. Canceling leaves
   the original bottle and transactions unchanged. New bottles cannot be
   created for future calendar months; existing future bottles remain accessible.

8. **Capacity changes:** The user may increase or decrease capacity during an
   open month. Overflow status is calculated live from spending versus capacity,
   so increasing capacity can remove an overflow state.

9. **Transactions:** Transactions are positive expenses only. Extra money is
   handled as a capacity adjustment. Refunds and negative transactions are not
   supported.

10. **Categories:** Categories can be permanently deleted only when no
    transactions or templates reference them. Otherwise, the app identifies
    the references. Category archiving is not available; previously archived
    categories are automatically restored without changing transactions.

11. **Category updates:** Recoloring a category updates every bottle that uses
    that category.

12. **Sealing:** The user confirms before sealing the selected open bottle.
    Sealing makes the bottle read-only and keeps it selected without creating
    another bottle. A sealed bottle hides the add-expense action and shows a
    cork when within capacity or a black wrap when overflowing. Sealing and
    unsealing animate the cork or wrap without changing the selected month.

13. **Unsealing:** A sealed bottle may be unsealed without losing its
    transactions. Unsealed bottles remain editable, and the app may have
    multiple unsealed bottles at once.

14. **Breaking a bottle:** The user must explicitly confirm before breaking the
    selected bottle, whether open or sealed. The app permanently deletes the
    bottle, all its transactions, and its capacity after a short minimalistic
    breaking animation. It does not create a replacement.

15. **Selection after breaking:** After a bottle is broken, the app selects the
    current month's bottle if it exists, otherwise the newest unsealed bottle,
    or the newest sealed bottle if no unsealed bottle exists. If no bottles
    remain, it returns to setup. The broken bottle must not reappear during the
    transition.

16. **Shelf:** The shelf groups sealed and unsealed bottles by calendar year,
    with years and months ordered newest first. Each bottle keeps the visual
    state shown on its bottle screen. Selecting a shelf bottle opens its bottle
    screen without opening the transactions popup.

17. **Date and locale behavior:** Calendar months, “today,” and transaction date
    validation use the device's current local timezone. Language follows the
    device locale, supports English and German, and falls back to English.
    Locale-sensitive text and formatting update while the app is open.

18. **Visual presentation:** The app uses a restrained, sophisticated light
    mint-green interface with layouts that adapt to screen size and text scaling.
    Category colors and hand-drawn bottle artwork remain distinct. The launcher
    icon is a distinct Bottled bottle with the mint-light visual identity.

19. **Transaction templates:** Templates define a title, category,
    positive amount, start date, and positive interval in months (default one).
    Matching templates apply when a bottle is created. Generated transactions
    use the configured day-of-month (clamped to the target month length when
    needed). On creation of a template, the user chooses separately whether to
    apply it to each matching open bottle. Existing generated transactions
    remain unchanged when their template is edited or deleted.
20. **Transaction title suggestions:** While entering a transaction title, the
    app suggests matching titles already used by transactions across bottles.
    Suggestions help repeat common expenses without restricting manual title
    entry.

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
   make it read-only, and keep it selected without creating another bottle.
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
2. The system shall allow a user to rename and recolor a category.
3. The curated category palette shall contain 30 visually distinct colors,
   with a CIE76 color difference of at least 25 between every pair, and each
   color shall be assigned to no more than one category at a time.
4. When a category is edited, its current color shall remain available to that
   category, while colors assigned to other categories shall not be selectable.
5. Categories shall continue to reserve their assigned colors.
6. If no unassigned color remains, the system shall prevent category creation
   and explain that no colors are available.
7. The system shall never delete a category referenced by transactions or
   templates.
8. The system shall not offer category archiving or restoration.
9. During upgrade, the system shall automatically restore previously archived
   categories without changing their transactions or category details.
10. All categories shall be available for new transactions and templates.
11. The system shall allow editing each category's name and color.
12. When the user requests permanent deletion of a category, the
    system shall require confirmation before deleting an unreferenced category.
13. If transactions reference the category, the system shall not
    delete it and shall list every containing bottle, including sealed bottles,
    and explain that transactions must be removed or recategorized before the
    category can be deleted. The bottle list shall show month and year only,
    without active or sealed status. Sealed bottles must be unsealed before
    their transactions can be changed.
14. The category management screen shall not display a descriptive subtitle.
    When a color is selected, tapping its chip shall open the color picker
    without a separate change-color action.
15. When the user chooses to edit a category, the category management screen
    shall scroll to the editing form at the top.
16. If a template references a category, the system shall prevent deletion and
    explain that the template must be removed or recategorized.

### Transactions

1. The system shall allow a user to add a positive expense to exactly one
   unsealed bottle and exactly one category.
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
9. When no categories are available in the add-transaction form, the
   system shall provide a rounded plus action to category management and retain
   the draft when the user returns.
10. The add-transaction form shall not select a category automatically, even
    when categories become available while preserving a draft. The user must
    select a category before saving. Editing retains the existing
    category.
11. The transactions popup shall visibly identify transactions generated from
    templates, including after a template is edited or deleted.
12. While the user types a transaction title, the system shall suggest
    matching titles from existing transactions across bottles, including
    matches anywhere within the title regardless of case. Suggestions shall
    update as the title changes, wrap using the app's chip style, and allow
    selecting a match to replace the entire title without dismissing the
    keyboard.

### Transaction templates

1. The settings menu shall provide access to template management.
2. The system shall allow creating, editing, and deleting templates with a
   trimmed non-empty title, positive euro amount, category, start date,
   and positive whole-month interval, defaulting to one month.
3. A template shall match its start month and every Nth month thereafter.
4. When a bottle is created, the system shall apply every matching template
   creating a normal expense on the template day of that month, clamped to the
   last day when needed.
5. When a template is created, the system shall ask separately for each
   matching unsealed bottle whether to apply it, and shall apply it only when
   the user agrees. Prompts shall be shown in ascending chronological bottle
   order. Sealed and nonmatching bottles shall not be changed.
6. Editing or deleting a template shall not change existing transactions.
7. The system shall not offer category-based pausing of templates.
8. Generated transactions shall obey the ordinary editing, deletion, and
   sealed-bottle rules and retain their template identification.
9. The template start date shall be selected using the date picker, and the
   selected day shall define the generated expense day in each matching month.
10. Template actions and markers shall use a dedicated template icon and
    category color cues consistent with the transaction editor and popup UI.

### Visualization and navigation

1. The bottle screen shall show the selected bottle's month and year, a settings
   menu, the proportional bottle illustration, and Bottle/Shelf bottom
   navigation. It shall show the header add action only for an unsealed bottle.
   The month and year shall remain visible on narrow screens.
2. The bottle screen shall not show category names, totals, or a category
   summary beside the bottle. The transactions popup shall show all categories
   with transactions and their euro totals.
3. The bottle screen shall show proportional colored bands and remaining money
   as labeled air above the liquid.
4. The bottle illustration and remaining amount shall adapt to available screen
   space and text scaling, with the bottle centered and the remaining amount
   legible.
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
   Categories without transactions shall not appear in the popup. When the
   bottle has transactions, the popup shall show the latest transaction date
   beneath its title; it shall omit the date for an empty bottle.
   When a category expands, the popup shall position its heading and the
   beginning of its transactions in view, including when another category
   collapses.
10. Tapping the bottle, including any band, shall open that popup with all
    categories collapsed. The bottle screen shall not add a separate action
    for opening expenses.
11. The bottle shall stack category bands from highest total spending at the
    bottom to lowest at the top. The transactions popup shall list category
    groups from lowest total spending at the top to highest at the bottom, so
    both surfaces place the highest-spending category at the bottom.
12. The shelf shall show sealed and unsealed bottles with month labels and the
    same active/sealed and within-capacity/overflowing visual states as the
    bottle screen.
13. Tapping a shelf bottle shall navigate to the bottle screen with that bottle
   selected, without opening the transactions popup.
14. The shelf shall group bottles by calendar year.
15. The shelf shall order year groups and bottles within each group newest first.
16. The shelf shall omit months for which no bottle exists.
17. The app shall use its mint-green light appearance regardless of the
    device's dark-mode or dynamic-color settings.
18. When the user swipes an open bottle's transaction right, the popup shall
    reveal an edit icon; swiping left shall reveal a delete icon. Tapping the
    edit icon shall open the editor, and tapping delete shall request
    confirmation. Tapping the transaction itself shall not open the editor.
19. When system Back is invoked from a top-level screen other than Bottle, the
    system shall navigate to Bottle. When system Back is invoked on Bottle,
    the system shall close the app immediately.
20. When the user taps the bottle month and year, the system shall open a
    month/year picker. It shall select an existing bottle for the chosen month;
    if none exists, it shall ask for explicit confirmation before creating a
    bottle for that month with the selected bottle's capacity and matching
    templates applied. If the
    user cancels, the system shall leave the selected bottle unchanged and
    create no bottle. The picker shall disable months after the current local
    month. Existing future bottles shall remain accessible from the shelf.
21. The shelf shall label an unsealed bottle as active rather than open.
22. The bottle, shelf, category-management, and transaction surfaces shall use
    a cohesive, sophisticated mint-light visual style with clear hierarchy,
    deliberate spacing, restrained motion, and polished controls while
    preserving the hand-drawn cartoon bottle artwork.
23. The shelf shall adapt its number of columns to the available width and
    text size, keeping bottle labels readable without horizontal scrolling.
24. The bottle's remaining amount shall be visually prominent. The transactions
    popup shall identify categories by name and amount, without relying on color
    alone.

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
- `Category(id, name, colorHex, icon)`; the legacy archive flag is cleared
  during upgrade.
- `Transaction(id, bottleId, categoryId, amountCents, title, timestamp)`; the
  nullable note column stores titles and retains legacy untitled transactions.
- `TransactionTemplate(id, title, categoryId, amountCents, startMonth, intervalMonths)`;
  generated transactions retain their template origin independently of the
  template's later deletion.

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
transactions, bank CSV import, notifications, Goal Tank,
monetization, and backup export/import are not v1 requirements.

## Requirement notation

Feature files use EARS statements:

- **Ubiquitous:** The system shall ...
- **Event-driven:** When ... the system shall ...
- **State-driven:** While ... the system shall ...
- **Unwanted behavior:** If ... the system shall ...
- **Optional:** Where ... the system shall ...
