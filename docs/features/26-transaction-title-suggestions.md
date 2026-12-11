# 26 Transaction Title Suggestions

## Description

Help the user quickly reuse titles from existing expenses while adding a
transaction, without limiting manual title entry.

## EARS requirements

- While the user types a transaction title, the system shall suggest matching
  titles from existing transactions across bottles.
- Suggestions shall update as the title changes and match anywhere within the
  title without case sensitivity.
- Suggestions shall appear inline with the transaction form using the app's
  existing chip style and wrap onto additional lines rather than requiring
  horizontal scrolling.
- The system shall show each matching title only once, regardless of how many
  transactions use it.
- When the user selects a suggestion, the system shall replace the complete
  title field contents, including any partially composed text, place the
  cursor at the end, and keep the keyboard available for continued editing.
- When the user selects a suggestion, the system shall allow the transaction
  to be saved normally.
- Suggestions shall not prevent entering or saving a title that is not in the
  suggestions.
- The system shall keep suggestions local and shall not require network access.

## Tasks

Agent status: Complete (Copilot)

- [x] Refine suggestions to wrap using the existing chip style and ensure
  selecting one replaces the complete title without hiding the keyboard.
- [x] Add local JVM coverage for case-insensitive substring matching, distinct
  results, and titles observed across bottles.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify substring suggestions update while typing, selecting
  one fills the title without hiding the keyboard, and unmatched titles can
  still be entered and saved.
