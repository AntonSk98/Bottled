# 06 Transactions Popup and Navigation

## Description

Provide the home navigation and grouped transaction popup used for both open
and sealed bottles.

## EARS requirements

- The home screen shall provide Bottle and Shelf bottom-navigation tabs.
- When the user taps the bottle, the system shall open the transactions popup.
- When the user taps a band or side label, the system shall open the popup
  with that category pre-expanded.
- The popup shall be collapsed by default and group rows by category.
- When a category row expands, the system shall show each transaction’s note,
  date, and amount.
- When the user taps outside or the close icon, the system shall close the
  popup.
- If the selected bottle is sealed, the popup shall be read-only.

## Tasks

Agent status: Unassigned

- [ ] Implement Bottle/Shelf navigation state.
- [ ] Build the modal popup with collapsed and expanded category rows.
- [ ] Connect bottle tap targets to optional pre-expansion.
- [ ] Add read-only behavior for sealed bottles and document manual dismissal
  verification.
