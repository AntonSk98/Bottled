# 25 Remove Category Archiving

## Description

Simplify category management from features 03 and 13 by removing archiving.
Previously archived categories are restored, and deletion remains safe for
transactions and the templates introduced by feature 24.

## EARS requirements

- The system shall not offer category archiving or restoration.
- During upgrade, the system shall automatically restore previously archived
  categories without changing category details or transactions.
- The system shall show all categories for editing and for new transactions
  and templates.
- When the user requests deletion of an unreferenced category, the system
  shall require confirmation before deleting it.
- If transactions or templates reference a category, the system shall prevent
  deletion and explain the references. Sealed bottles shall remain read-only.
- If a storage operation fails, the system shall report the failure without
  claiming the operation succeeded.

## Tasks

Agent status: Complete (Copilot)

- [x] Remove archive and restore controls and allow safe category deletion.
- [x] Restore previously archived categories during database migration.
- [x] Update category deletion guards.
- [x] Update transaction and template category selection.
- [x] Add local JVM coverage for migration and category reference safety.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify restored categories, category editing and deletion, and
  transaction and template selection in English and German.
- [x] Replace the outdated category screenshot with the current screen.
