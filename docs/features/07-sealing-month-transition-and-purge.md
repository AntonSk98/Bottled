# 07 Sealing, Month Transition, and Purge

## Description

Handle the boundary between calendar months, animated sealing, and destructive
replacement of the current open bottle.

## EARS requirements

- When the app detects a new month with an unsealed prior bottle, the system
  shall show a short confirmation window.
- When the user confirms sealing, the system shall seal the prior bottle, play
  the cork animation, and place it on the shelf.
- When the user waits, the system shall keep the prior bottle editable and
  block the next month’s bottle.
- While a bottle is sealed, the system shall prevent capacity and transaction
  edits.
- When the user invokes purge, the system shall explain permanent deletion and
  require explicit confirmation.
- When purge is confirmed, the system shall delete only the current unsealed
  bottle and its transactions, play the hammer-smash animation, and create a
  replacement bottle.
- If an older bottle is unsealed when the app starts, the system shall block
  creation of the current month until that bottle is sealed or purged.
- If the latest bottle is sealed and calendar months were skipped, the system
  shall create only the current month’s bottle.

## Tasks

Agent status: Unassigned

- [ ] Detect month transition and persist the pending-seal state.
- [ ] Build the seal confirmation window and cork animation.
- [ ] Implement sealed-state write protection.
- [ ] Connect sealed-bottle history to the read-only popup and manually verify
  it; Shelf integration is pending feature 08.
- [ ] Build purge confirmation, deletion transaction, replacement creation,
  and hammer animation.
- [ ] Add tests for wait, confirm, purge, and one-open-bottle invariants.
- [ ] Add tests for reopening after skipped months and years.
