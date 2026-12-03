# 02 First Launch and Open Bottle

## Description

Guide a new user through creating the first bottle and provide the editable
open-bottle state for the current calendar month.

## EARS requirements

- When the app has no bottle, the system shall show a short first-launch setup
  flow requiring a capacity in euro cents.
- When setup completes, the system shall create one unsealed bottle for the
  current calendar month.
- The system shall determine the current calendar month and “today” using the
  device’s local timezone.
- While a bottle is unsealed, the system shall show its month and allow its
  capacity to be increased or decreased.
- If capacity or spending changes, the system shall derive remaining and
  overflow values from the latest data.
- The system shall prevent creation of more than one unsealed bottle.

## Tasks

Agent status: Unassigned

- [ ] Implement first-launch setup state and validation.
- [ ] Add the open bottle entity, DAO, repository, and ViewModel state.
- [ ] Add capacity editing with integer-cent validation.
- [ ] Implement pure remaining/overflow calculations and unit tests.
