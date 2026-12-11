# 27 Category Spending Order

## Description

Keep bottle layer and transaction popup category order aligned with total
spending, building on features 05 and 06.

## EARS requirements

- When the bottle shows category spending, the system shall place the
  highest-spending category at the bottom of the bottle and lower-spending
  categories above it.
- When the user opens the transactions popup, the system shall list category
  groups from lowest total spending at the top to highest at the bottom.
- Category totals shall use positive transaction euro cents from the selected
  bottle.

## Tasks

Agent status: Complete (Copilot session)

- [x] Order bottle layers and transaction popup groups by selected-bottle
  category spending totals.
- [x] Add JVM tests verifying highest-spending categories are at the bottom of
  both surfaces.
- [x] Manually verify bottle layer and popup category order with several
  categories having different expense totals.
