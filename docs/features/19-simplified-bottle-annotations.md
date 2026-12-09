# 19 Simplified Bottle Annotations

## Description

Simplify the bottle annotations and popup entry point, building on features 05,
06, and 17.

## EARS requirements

- When the user taps the bottle, including a category band, the system shall
  open the transactions popup with all categories collapsed.
- The bottle screen shall not show category labels or a category summary;
  category names and totals shall appear in the transactions popup.
- The bottle shall retain its accessible action for opening the popup, without
  separate category-opening actions.

## Tasks

Agent status: Complete (Copilot)

- [x] Simplify bottle and category-label interactions and accessibility.
- [x] Remove band marks while retaining readable category-color circles.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify bottle and band taps, non-interactive labels, and the
  annotations with small and large category amounts.
