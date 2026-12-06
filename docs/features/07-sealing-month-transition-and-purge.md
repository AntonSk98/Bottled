# 07 Manual Sealing, Bottle Dating, and Purge

## Description

Allow deliberate sealing, selecting or creating monthly bottles, and purging
the selected open bottle.

## EARS requirements

- Calendar month changes shall not automatically seal a bottle, create
  another bottle, or show a reminder.
- The settings menu shall offer a manual seal action with a bottle-seal icon.
- When the user chooses to seal the open bottle, the system shall ask for
  confirmation; canceling shall leave it open and editable.
- When the user confirms sealing, the system shall make the selected bottle
  read-only and keep it selected. If no bottle exists for the current local
  month, it shall create an open bottle for that month using the sealed
  bottle's capacity without navigating to it. Shelf integration is specified
  in feature 08.
- The month/year picker shall select an existing bottle for the chosen month.
  If none exists, it shall ask for confirmation before creating and selecting
  an empty bottle with the selected bottle's capacity. Canceling shall leave
  the selected bottle and its transactions unchanged.
- While a bottle is sealed, the system shall prevent capacity and transaction
  edits and hide the add-expense action. If it is within capacity, it shall
  display a cork; if overflowing, it shall display a black wrap instead.
- When the user unseals a bottle, the system shall preserve its transactions
  and allow edits. Multiple bottles may be unsealed at once.
- When sealing or unsealing succeeds, the system shall animate the cork or
  black wrap into or out of place without changing the selected bottle.
- When the settings menu closes after unsealing, the system shall keep its
  contents stable until the menu is no longer visible.
- The settings menu shall offer to break the selected bottle whether it is
  open or sealed; breaking a sealed bottle shall not require unsealing it first.
- When the user invokes purge, the system shall explain permanent deletion and
  require explicit confirmation.
- When purge is confirmed, the system shall delete only the selected bottle,
  whether open or sealed, and its transactions, play a minimalistic hammer
  strike with falling glass fragments, and select the current month's bottle
  if available, otherwise the newest unsealed bottle or, if none are unsealed,
  the newest sealed bottle. If no bottles remain, it shall show setup, without
  creating a replacement or briefly showing the broken bottle intact again.
- The budget adjustment action shall use a recognizable budget icon.

## Tasks

Agent status: Complete (Copilot)

- [x] Keep calendar-month changes free of automatic sealing, reminders, or
  bottle creation.
- [x] Keep the sealed bottle selected after confirmation, while creating a
  current-month bottle only if none exists.
- [x] Use the month/year picker to select an existing bottle or create an
  empty bottle without changing the selected bottle.
- [x] Support multiple open bottles and unsealing an existing bottle without
  losing transactions.
- [x] Implement sealed-state write protection.
- [x] Show the selected sealed bottle read-only with an unseal action; Shelf
  history integration remains pending feature 08.
- [x] Implement the cork and overflow-wrap states, sealing and unsealing
  animations, hidden add action, and stable settings-menu dismissal.
- [x] Implement guarded deletion and selection of an existing bottle or setup.
- [x] Keep the broken bottle from reappearing while deletion is observed.
- [x] Test the transition when the database observation is delayed.
- [x] Implement the break action, independent confirmation, hammer-smash
  animation, and budget adjustment icon.
- [x] Test deletion, sealed-bottle protection, and selection after deletion.
- [x] Add tests for manual seal persistence, retained selection,
  replacement creation, and multiple-open-bottle invariants.
- [x] Add tests for month/year selection and creation from sealed bottles and
  open bottles with and without transactions.
- [x] Manually verify sealing without navigation, cancellation, unsealing,
  existing-month selection, new-month creation, cork and black-wrap animations,
  the hidden add action, and flicker-free settings-menu dismissal.
- [x] Manually verify the budget icon, break confirmation, hammer animation,
  permanent deletion, and resulting bottle or setup screen without the broken
  bottle reappearing.
