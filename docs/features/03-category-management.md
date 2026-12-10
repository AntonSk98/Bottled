# 03 Category Management

## Description

Provide a full-screen category editor with curated colors and safe handling of
categories referenced by transactions or templates. Feature 25 removes
category archiving.

## EARS requirements

- The system shall start with no categories.
- When the user saves a trimmed, non-empty name and a color from the curated
  category palette, the system shall create a category available to new
  transactions.
- When the user enters a blank name or a color outside the curated palette, the
  system shall reject the category input.
- The curated category palette shall contain 30 visually distinct colors, with
  a CIE76 color difference of at least 25 between every pair, and the system
  shall assign each color to no more than one category at a time.
- When the user edits a category, the system shall keep its current color
  selectable for that category and hide colors assigned to other categories.
- When a color is selected, tapping its chip shall open the color picker;
  the screen shall not show a separate change-color action or descriptive
  subtitle, as specified by feature 14.
- The system shall keep assigned categories' colors reserved.
- If all palette colors are assigned, the system shall prevent category
  creation and explain that no colors are available.
- When the user edits a category, the system shall update its name or
  color in current and historical views.
- When the user chooses to edit a category, the screen shall scroll to its
  editing form at the top.
- When the user confirms deletion of an unreferenced category, the
  system shall permanently delete it and release its color.
- If a category is referenced by transactions, the system shall
  retain it and list all containing bottles so their transactions can be
  recategorized. Sealed bottles must be unsealed before their transactions
  can be changed.
- If a category is referenced by templates, the system shall retain
  it and explain that those templates must be removed or recategorized, as
  specified by feature 24.
- When the user opens category management from the bottle screen, the system
  shall provide it in the settings menu with a category icon.

## Tasks

Agent status: Complete (Copilot session)

- [x] Create the category entity, DAO, repository, and ViewModel.
- [x] Build the categories screen with create, edit, archive, and restore.
- [x] Add a curated palette, unique color assignment, and validation.
- [x] Add tests for archive safety, historical references, and color uniqueness.
- [x] Manually verify category creation, editing, archiving, and restoration.
