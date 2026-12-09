# 23 Focused Bottle Screen

## Description

Build on features 05, 06, and 19 by keeping category details in the existing
transactions popup rather than around the bottle.

## EARS requirements

- The bottle screen shall show the bottle and remaining amount without category
  names, totals, or a category summary.
- When the user taps the bottle or any band, the system shall open the
  existing transactions popup with categories collapsed.
- The system shall not add a separate button or hint for opening expenses.
- The transactions popup shall continue to show all used categories, their
  totals, and their transactions for open and sealed bottles.

## Tasks

Agent status: Complete (Copilot)

- [x] Remove category annotations while preserving the bottle, remaining
  amount, animations, and popup interaction.
- [x] Run the relevant local JVM build and tests.
- [x] Update the README and screenshots to reflect the bottle screen and popup.
- [x] Manually verify the screen and popup with 30 categories, enlarged text,
  sealed and empty bottles, and bottle animations.
