# 06 Transactions Popup and Navigation

## Description

Provide the home navigation and grouped transaction popup used for both open
and sealed bottles.

## EARS requirements

- The home screen shall provide Bottle and Shelf bottom-navigation tabs.
- The bottle header shall show the current month and year, a plus action, and a
  settings menu, keeping the complete month and year visible at narrow widths.
- When the user taps the plus action, the system shall open the add-transaction
  form.
- The settings menu shall provide access to category management with a
  category icon.
- When the user taps the bottle, the system shall open the transactions popup.
- When the user taps a band or side label, the system shall open the popup
  with that category pre-expanded.
- The popup shall be collapsed by default and group rows by category.
- When a category row expands, the system shall show each transaction’s title,
  date, and amount.
- When the user swipes an open-bottle transaction right, the popup shall reveal
  an edit icon; swiping left shall reveal a delete icon.
- When the user taps the revealed edit icon, the system shall open its edit
  form. Tapping the transaction itself shall not open the editor. Tapping the
  delete icon shall request confirmation.
- Existing transactions without a title shall display a localized placeholder.
- When the user taps outside or the close button, the system shall close the
  popup.
- If the selected bottle is sealed, the popup shall be read-only.

## Tasks

Agent status: In progress (Copilot)

- [ ] Implement and manually verify Bottle/Shelf navigation state.
  Blocker: The Shelf History screen is pending feature 08; navigation still
  needs manual verification.
- [ ] Build and manually verify the modal popup with collapsed and expanded
  category rows.
  Blocker: Popup interaction and dismissal still need manual verification.
- [ ] Connect and manually verify bottle tap targets and optional pre-expansion.
  Blocker: Tap behavior still needs manual verification.
- [ ] Add and verify read-only popup behavior for sealed bottles.
  Blocker: Sealed-bottle history is pending features 07 and 08.
