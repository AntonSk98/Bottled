# 04 Transaction Management

## Description

Enable fast entry and maintenance of positive expenses assigned to exactly one
category in the open bottle.

## EARS requirements

- When the user adds a transaction, the system shall require a positive euro
  amount and one non-archived category.
- When the user opens the add form, the system shall focus amount entry first
  and default the date to today in the device’s local timezone.
- The system shall store the amount as integer cents and an optional note.
- The system shall allow a date only within the open bottle’s calendar month.
- While a bottle is unsealed, the system shall allow transaction editing and
  deletion.
- While a bottle is sealed, the system shall expose transactions read-only.

## Tasks

Agent status: Unassigned

- [ ] Create the transaction entity, DAO, repository, and validation rules.
- [ ] Build the amount-first add/edit form and category chips.
- [ ] Implement transaction deletion with explicit confirmation.
- [ ] Add tests for cents conversion, date bounds, and category assignment.
