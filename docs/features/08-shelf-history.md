# 08 Shelf History

## Description

Display sealed bottles as a visual monthly history with distinct healthy and
overspent states.

## EARS requirements

- The shelf shall display sealed bottles in calendar order with month labels.
- The shelf shall group bottles into calendar-year sections.
- The shelf shall show the newest year section and newest month first.
- The shelf shall omit months and years for which no bottle exists.
- When a sealed bottle is within capacity, the shelf shall show a cork, clear
  air gap, pastel bands, and a sparkle.
- If a sealed bottle is overspent, the shelf shall show a popped cork, crack,
  spill, and capped puddle.
- When the user taps a sealed bottle, the system shall open its read-only
  transactions popup.

## Tasks

Agent status: Unassigned

- [ ] Query and order sealed bottles for the shelf.
- [ ] Group history by year and preserve year-aware month ordering.
- [ ] Draw healthy and overspent bottle variants.
- [ ] Add shelf tap targets and read-only detail state.
- [ ] Document manual checks for empty, one-bottle, many-bottle, and
  multi-year shelves.
