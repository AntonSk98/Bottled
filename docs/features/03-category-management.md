# 03 Category Management

## Description

Provide a full-screen category editor with curated colors, archive/restore
behavior, and safe handling of categories referenced by transactions.

## EARS requirements

- The system shall start with no categories.
- When the user saves a valid name and color, the system shall create a
  category available to new transactions.
- When the user edits a category, the system shall update its name or color
  in current and historical views.
- If a category is referenced by a transaction, the system shall archive it
  instead of hard-deleting it.
- While a category is archived, the system shall hide it from new-transaction
  pickers and retain its historical totals.
- When the user restores an archived category, the system shall make it
  available to new transactions again.

## Tasks

Agent status: Unassigned

- [ ] Create the category entity, DAO, repository, and ViewModel.
- [ ] Build the categories screen with create, edit, archive, and restore.
- [ ] Add curated pastel color selection and validation.
- [ ] Add tests for archive safety and historical references.

