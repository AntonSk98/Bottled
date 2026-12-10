# 13 Archived Category Deletion

## Description

Extend category management from feature 03 and transaction editing from
features 04 and 10 with safe permanent deletion. Feature 25 removes archiving.

## EARS requirements

- When the user requests deletion of a category with no transaction
  or template references, the system shall request confirmation before permanently
  deleting it and releasing its color.
- If transactions reference the category, the system shall retain it
  and show all distinct bottles containing those transactions, including sealed
  bottles, and explain that their transactions must be removed or recategorized
  before the category can be deleted. The affected-bottle list shall show
  month and year only, without active or sealed status.
- While a bottle is sealed, its transactions shall remain read-only and the
  localized deletion dialog shall tell the user to unseal sealed bottles before
  editing them.
- If references change before deletion, the system shall recheck them and
  shall not delete a referenced category.
- If templates reference the category, the system shall explain that they must
  be removed or recategorized before deletion, as specified by feature 24.
- If a storage operation fails, the system shall show an error without claiming
  that deletion succeeded.

## Tasks

Agent status: Complete (Copilot)

- [x] Enforce archived-category edit restrictions and atomic deletion safety.
- [x] Add confirmed deletion and a localized, scrollable list of affected bottles.
- [x] Add local JVM tests for deletion, references, archive state, and errors.
- [x] Manually verify archived edit and restore, cancellation and deletion of an
  unused category, the bottle list including sealed bottles, recategorization,
  and deletion after references are removed, in English and German.
