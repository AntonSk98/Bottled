# 10 Transaction and Bottle Refinement

## Description

Refine the open-bottle experience after features 04, 05, and 06: maintain
transactions from the grouped popup, improve keyboard usability, and polish
the bottle screen artwork.

## EARS requirements

- The bottle screen shall not show a separate expenses block beneath the bottle.
- When adding or editing a transaction, the system shall require a non-empty
  trimmed title, shown before the amount.
- When the form opens, the system shall leave inputs unfocused and keep the
  keyboard closed until the user selects an input.
- Existing untitled transactions shall remain visible with a localized
  placeholder and require a title when edited.
- An edited transaction may retain its existing archived category but may not
  be assigned to another archived category.
- The transaction form shall keep its actions accessible with the keyboard
  open and use one scroll area for the form and its categories.
- The bottle header shall show the full month and year at narrow widths.
- When the user swipes an open-bottle transaction right or left, the system
  shall reveal an edit or delete icon respectively.
- When the user taps the revealed edit icon, the system shall open the edit
  form. Tapping the transaction itself shall not open the form.
- When the user taps the revealed delete icon, the system shall request
  confirmation before deletion.
- If an operation fails, the system shall show the error without closing its
  dialog.
- Sealed-bottle transactions shall remain read-only.
- The settings icon and overflow artwork shall be visually refined, with foam,
  drips, a crack leak, and a puddle.

## Tasks

Agent status: In progress (Copilot)

- [ ] Implement and validate title-first transaction entry, including legacy
  untitled transactions and keyboard accessibility.
  Blocker: Keyboard and form behavior still need manual device verification.
- [ ] Move transaction editing and confirmed deletion into the grouped popup.
  Blocker: Popup gestures still need manual device verification.
- [ ] Open the editor only from its action button and keep inputs unfocused
  when the form opens.
  Blocker: Button and keyboard behavior still need manual device verification.
- [ ] Replace long-press deletion with swipe-revealed edit and delete actions.
  Blocker: Swipe gestures and revealed icons still need manual device verification.
- [ ] Remove nested category scrolling and fit the complete month and year.
  Blocker: Scrolling and header sizing still need manual device verification.
- [ ] Remove the separate expenses block and refine the gear and overflow art.
  Blocker: Visual appearance still needs manual device verification.
- [x] Test title validation, legacy transactions, archived categories, and
  transaction operation errors on the JVM.
- [ ] Manually verify forms, popup gestures, and artwork on an Android device.
  Blocker: The updated UI has not yet been manually exercised on a device.
