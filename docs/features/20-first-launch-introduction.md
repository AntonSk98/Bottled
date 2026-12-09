# 20 First-Launch Introduction

## Description

Introduce the app before the first-bottle setup from feature 02, using
independent animated example illustrations without creating user data.

## EARS requirements

- When a fresh installation starts, the system shall show an animated
  introduction before bottle setup, without initializing bottle data.
- The introduction shall explain monthly budgets, categorized expenses,
  remaining money and overflow, and the shelf and sealing.
- The system shall provide Next and Back navigation, without a Skip action.
  System Back shall return to the previous page or close the app on page one.
- When the user completes the last page, the system shall remember completion
  locally and show the existing setup. If saving completion fails, the system
  shall report the error and allow retrying.
- If an installation already has the app's database, the system shall not show
  the introduction. Breaking all bottles shall not show it again.
- The introduction shall preserve the current page across configuration
  changes, support English and German, and remain usable with large text.

## Tasks

Agent status: Complete (Copilot)

- [x] Implement the independent animated introduction and localized navigation.
- [x] Persist completion and preserve existing installations and setup behavior.
- [x] Add local JVM coverage for first-launch and completion behavior.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify navigation, animations, localization, large text, restart,
  existing installations, and setup after the last bottle is broken.
