# 16 Transaction Category Action

## Description

Extend the add-transaction form from feature 04 with direct access to category
management when no active category is available.

## EARS requirements

- When the add-transaction form has no active categories, the system shall
  show an accessible, rounded plus button next to the category heading instead
  of an empty-category message.
- The plus button shall use the same background color as the save button.
- The plus button shall be visually compact while retaining an accessible
  touch target.
- When the user selects that action, the system shall open category management.
- When the user returns to the bottle screen, the system shall restore the
  add-transaction form and its entered values.
- When an active category becomes available and no category is selected, the
  system shall select the first active category.

## Tasks

Agent status: In progress (Copilot)

- [x] Add the category management action and preserve the transaction draft.
- [x] Remove obsolete empty-category messages and update localization.
- [x] Place an accessible plus action beside the category heading without
  leaving an empty category-list gap.
- [x] Give the plus action a visible rounded button treatment.
- [x] Match the plus button's background to the save button.
- [x] Make the plus button visually compact while preserving its touch target.
- [x] Run the relevant JVM build or tests.
- [ ] Manually verify the button color and spacing, action, return navigation,
  and draft on a device.
  Blocker: No Android device or ADB is available in this session.
