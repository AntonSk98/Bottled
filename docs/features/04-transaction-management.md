# 04 Transaction Management

## Description

Enable fast entry and maintenance of positive expenses assigned to exactly one
category in the open bottle.

## EARS requirements

- When the user adds a transaction, the system shall require a positive euro
  amount and one non-archived category.
- When the user opens the add form, the system shall focus amount entry first
  and default the date to today in the device’s local timezone when it belongs
  to the open bottle’s month; otherwise it shall use the nearest valid date in
  that month.
- The system shall store the amount as integer cents and an optional note.
- The system shall allow a date only within the open bottle’s calendar month.
- While a bottle is unsealed, the system shall allow transaction editing and
  deletion.
- While a bottle is sealed, the system shall expose transactions read-only.

## Tasks

Agent status: Complete (Copilot)

- [x] Create the transaction entity, DAO, repository, and validation rules.
- [x] Build the amount-first add/edit form and category chips.
- [x] Implement transaction deletion with explicit confirmation.
- [x] Add tests for cents conversion, date bounds, and category assignment.
- [x] Manually verify amount focus, date selection, category assignment, and
  transaction add/edit/delete behavior in the Android 35 emulator.
