# 13 Archived Category Deletion

## Description

Extend category management from feature 03 and transaction editing from
features 04 and 10 with safe permanent deletion of archived categories.

## EARS requirements

- While a category is archived, the system shall prevent editing its name and
  color until it is restored.
- When the user requests deletion of an archived category with no transaction
  references, the system shall request confirmation before permanently
  deleting it and releasing its color.
- If transactions reference the archived category, the system shall retain it
  and show all distinct bottles containing those transactions, including sealed
  bottles, and explain that they must be recategorized first.
- While a bottle is sealed, its transactions shall remain read-only and the
  user shall be told to unseal it before recategorizing.
- If references or archive status change before deletion, the system shall
  recheck them and shall not delete a referenced or active category.
- If a storage operation fails, the system shall show an error without claiming
  that deletion succeeded.

## Tasks

Agent status: In progress (Copilot)

- [x] Enforce archived-category edit restrictions and atomic deletion safety.
- [x] Add confirmed deletion and a localized, scrollable list of affected bottles.
- [x] Add local JVM tests for deletion, references, archive state, and errors.
- [ ] Manually verify archived edit and restore, cancellation and deletion of an
  unused category, the bottle list including sealed bottles, recategorization,
  and deletion after references are removed, in English and German.
  Blocker: No Android device or ADB is available in this session.
