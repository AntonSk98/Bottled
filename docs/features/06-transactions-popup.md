# 06 Transactions Popup and Navigation

## Description

Provide the home navigation and grouped transaction popup used for both open
and sealed bottles.

## EARS requirements

- The home screen shall provide Bottle and Shelf bottom-navigation tabs.
- The bottle header shall show the selected bottle's month and year and a
  settings menu, keeping the complete month and year visible at narrow widths.
  The plus action shall be visible only while the selected bottle is unsealed.
- When the user taps the plus action, the system shall open the add-transaction
  form.
- The settings menu shall provide access to category management with a
  category icon.
- When system Back is invoked from a top-level screen other than Bottle, the
  system shall navigate to Bottle. When system Back is invoked on Bottle, the
  system shall close the app immediately.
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

Agent status: Complete (Copilot)

- [x] Implement Bottle/Shelf bottom-navigation selection state.
- [x] Manually verify Bottle/Shelf navigation; the Shelf screen remains a
  placeholder until feature 08 is implemented.
- [x] Build the modal popup with collapsed and expanded category rows.
- [x] Manually verify popup interaction and dismissal.
- [x] Connect bottle, band, and side-label tap targets with optional category
  pre-expansion.
- [x] Manually verify tap targets and optional pre-expansion.
- [x] Disable transaction edit and delete actions in the popup for sealed
  bottles.
- [x] Implement Back navigation to Bottle and immediate app exit from Bottle.
- [x] Manually verify return-to-Bottle navigation and immediate app exit.
