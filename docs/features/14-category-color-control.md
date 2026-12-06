# 14 UI and Wording Refinements

## Description

Simplify the setup and category screens from features 02 and 03, and align
English and German wording for their controls and the transaction form.

## EARS requirements

- When a category color is selected, the system shall open the color picker
  when the user taps its chip and shall not show a separate change-color action.
- If no color is selected and colors are available, the system shall offer a
  color selection action.
- The category management screen shall not display a descriptive subtitle.
- The first-launch setup screen shall not display a descriptive subtitle.
- German save actions shall use the single-word label „Speichern“.
- English save actions shall use the single-word label "Save".
- English wording shall reflect the corresponding German onboarding, budget,
  transaction, and category messages.

## Tasks

Agent status: In progress (Copilot)

- [x] Remove the redundant change-color action while preserving color selection.
- [x] Remove the category management subtitle.
- [x] Remove the setup subtitle and its unused localized strings.
- [x] Shorten German save-action labels.
- [x] Align English labels and messages with the German resources.
- [x] Run the relevant JVM build or tests.
- [ ] Manually verify color selection, the category and setup screens, and save
  actions in English and German on a device.
  Blocker: No Android device or ADB is available in this session.
