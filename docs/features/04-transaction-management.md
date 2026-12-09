# 04 Transaction Management

## Description

Enable fast entry and maintenance of positive expenses assigned to exactly one
category in the open bottle. Feature 10 tracks subsequent form and interaction
changes and their verification.

## EARS requirements

- When the user adds a transaction, the system shall require a positive euro
  amount and one non-archived category.
- The add form shall start without a selected category and shall not select one
  automatically when the available categories change.
- When the user opens the add or edit form, the system shall leave all inputs
  unfocused and keep the keyboard closed until the user selects an input.
- The form shall default the date to today in the device’s local timezone when
  it belongs to the open bottle’s month; otherwise it shall use the nearest
  valid date in that month.
- While the selected bottle is unsealed, when the user taps the bottle
  screen’s header plus action, the system shall open the title-first add form.
  The plus action shall be hidden for sealed bottles.
- The system shall store the amount as integer cents and require a non-empty,
  trimmed title on creation and editing.
- When an expense input uses `.` or `,`, the system shall treat it as the
  decimal separator in every locale. The system shall also accept the locale's
  decimal separator and shall not accept thousands grouping.
- Existing transactions without a title shall remain visible and require a
  title when edited.
- The transaction form shall keep save and cancel accessible with the keyboard
  open.
- The transaction form shall use one scroll area for the form and categories.
- When no active category is available, the add-transaction form shall offer a
  rounded plus action to category management and preserve the draft on return,
  as specified by feature 15.
- The system shall allow a date only within the open bottle’s calendar month.
- While a bottle is unsealed, the system shall allow transaction editing and
  deletion.
- When editing a transaction in an archived category, the system shall retain
  that category unless the user selects an active replacement.
- While a bottle is sealed, the system shall expose transactions read-only.

## Tasks

Agent status: Complete (Copilot)

- [x] Create the transaction entity, DAO, repository, and validation rules.
- [x] Build the initial transaction form and category chips.
- [x] Implement transaction deletion with explicit confirmation.
- [x] Add tests for cents conversion, date bounds, and category assignment.
- [x] Manually verify the original transaction form, date selection, category
  assignment, and transaction add/edit/delete behavior.
