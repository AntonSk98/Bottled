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
- When the user taps a band, the system shall open the collapsed popup.
- The popup shall show each used category's name and euro total.
- The popup shall be collapsed by default and group rows by category.
- When the bottle contains expenses, the popup shall show the latest expense
  date below its title; an empty bottle shall show no date.
- Categories without transactions shall not appear after transactions are
  reassigned or deleted.
- Each category row shall show an expansion indicator that changes with its
  state and provide an accessible expand or collapse action.
- When the user taps a category row, the system shall toggle its expansion.
- When a category row expands, the system shall show each transaction’s title,
  date, and amount.
- When a category expands, the popup shall position its heading and the
  beginning of its transactions in view, including when another category
  collapses.
- The popup shall identify template-generated transactions, as specified by
  feature 24.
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

- [x] Keep the expanded category and beginning of its transactions in view
  when switching categories.
- [x] Run the relevant local JVM build.
- [x] Manually verify switching between categories with long transaction
  lists, including open and sealed bottles and enlarged text.
- [x] Add visible and accessible category expansion and collapse indicators.
- [x] Run the relevant local JVM build.
- [x] Manually verify category indicators and expand/collapse actions in the
  transactions popup, including with enlarged text.
- [x] Implement Bottle/Shelf bottom-navigation selection state.
- [x] Manually verify Bottle/Shelf navigation.
- [x] Build the modal popup with collapsed and expanded category rows.
- [x] Manually verify popup interaction and dismissal.
- [x] Connect the bottle and its bands to the transactions popup.
- [x] Manually verify bottle tap targets.
- [x] Disable transaction edit and delete actions in the popup for sealed
  bottles.
- [x] Implement Back navigation to Bottle and immediate app exit from Bottle.
- [x] Manually verify return-to-Bottle navigation and immediate app exit.
- [x] Remove categories from the popup when their last transaction is deleted or
  reassigned.
