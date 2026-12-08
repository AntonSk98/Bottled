# 08 Bottle Shelf

## Description

Display all bottles as a visual monthly shelf, preserving their bottle-screen
appearance and distinguishing sealed, open, and overspent states.

## EARS requirements

- The shelf shall display sealed and unsealed bottles in calendar order with
  month labels.
- The shelf shall group bottles into calendar-year sections.
- The shelf shall show the newest year section and newest month first.
- The shelf shall omit months and years for which no bottle exists.
- Each shelf bottle shall use the same visual state as on the bottle screen,
  showing whether it is active or sealed and whether it is within capacity or
  overflowing.
- The shelf shall label an unsealed bottle as active rather than open.
- The shelf shall adapt its column count to the available width and text size,
  keeping bottle labels readable without horizontal scrolling.
- When the user taps a shelf bottle, the system shall navigate to the bottle
  screen with that bottle selected; it shall not open the transactions popup.
- The selected bottle shall retain its normal editability: sealed bottles are
  read-only and unsealed bottles are editable.

## Tasks

Agent status: Complete (Copilot)

- [x] Query and order all bottles for the shelf.
- [x] Group bottles by year and preserve year-aware month ordering.
- [x] Render bottle states consistently with the bottle screen.
- [x] Make shelf taps select and navigate to the bottle without opening a
  transactions popup.
- [x] Document manual checks for an empty shelf; one and many bottles; all
  open/sealed and within-capacity/overflowing combinations; ordering across
  multiple years; and tap navigation without a popup.
- [x] Manually verify the documented shelf behavior in the running app.
