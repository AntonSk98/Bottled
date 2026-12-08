# 09 Quality, Accessibility, and Localization

## Description

Ensure the delivered slices are testable, readable, localized, and usable
without relying on color or animation alone.

## EARS requirements

- The system shall expose meaningful content descriptions for controls and
  bottle states.
- The system shall provide English and German strings through Android
  resources.
- If a device locale is unsupported, the system shall use English.
- When the device locale changes while the app is visible, the system shall
  update locale-sensitive labels and formatting without requiring a restart.
- Save-action labels shall use "Save" in English and "Speichern" in German, as
  specified by feature 14.
- The system shall preserve sufficient contrast and visible text labels for
  category meaning.
- The system shall retain the mint-green light appearance when the device uses dark
  mode or dynamic colors.
- The system shall provide a unit test for every pure bottle-math function.
- The system shall keep animations short, restrained, and non-essential to
  understanding the resulting state.

## Tasks

Agent status: Complete (Copilot)

- [x] Add content descriptions and semantic labels to all primary controls.
- [x] Complete English/German resources and locale fallback verification.
- [x] Perform manual accessibility checks for contrast, labels, and
  animation-independent states.
- [x] Run the project build and targeted local-JVM tests for every feature
  slice.
- [x] Use observable Compose locale state so locale-sensitive text and
  formatting update when the device locale changes.
- [x] Remove obsolete UI resources and resolve actionable Compose and Android
  lint findings without changing product behavior.
- [x] Manually verify locale changes while bottle, shelf, category, and
  transaction surfaces are visible.
