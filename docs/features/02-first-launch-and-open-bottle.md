# 02 First Launch and Open Bottle

## Description

Guide a new user through creating the first bottle and provide the editable
open-bottle state for the current calendar month.

## EARS requirements

- When the app has no bottle, including after the last bottle is broken, the
  system shall show a short setup flow requiring a capacity in euros.
- When setup completes, the system shall create one unsealed bottle for the
  current calendar month.
- If a bottle for the current month already exists when setup creates the
  first bottle, the system shall select it instead of creating a duplicate.
- If setup cannot save or find the bottle because of a storage failure, the
  system shall show a localized error and allow the user to retry.
- The system shall determine the current calendar month and “today” using the
  device’s local timezone.
- While a bottle is unsealed, the system shall show its month and allow its
  capacity to be increased or decreased.
- If capacity or spending changes, the system shall derive remaining and
  overflow values from the latest data.
- The system shall allow multiple unsealed bottles for different months and at
  most one bottle per month. Feature 07 specifies monthly bottle selection.

## Tasks

Agent status: In progress (Copilot)

- [x] Implement first-launch setup state and validation.
- [x] Select an existing current-month bottle during setup and report storage
  failures without showing a duplicate-month error.
- [x] Add JVM tests for setup conflicts, failed saves, and duplicate submits.
- [x] Add the open bottle entity, DAO, repository, and ViewModel state.
- [x] Add capacity editing with integer-cent validation.
- [x] Implement pure remaining/overflow calculations and unit tests.
- [ ] Manually verify first-launch and open-bottle UI behavior.
  - Blocked: Both screens were visually checked on the connected phone, but
    amount entry and submission were not manually exercised.
