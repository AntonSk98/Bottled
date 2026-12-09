# 21 Distinct Category Colors

## Description

Replace the category palette from feature 03 with 30 more distinct colors to
make the category bands from feature 05 easier to distinguish.

## EARS requirements

- The category palette shall contain 30 colors with a CIE76 color difference of
  at least 25 between every pair.
- Each palette color shall remain assignable to at most one category, including
  archived categories.
- When all colors are assigned, the localized message shall state the correct
  palette limit of 30 categories.
- The transactions popup shall identify categories without relying on color
  alone.
- The revised palette shall not migrate existing category colors; a fresh
  installation is required to use it with existing pre-release data.

## Tasks

Agent status: Complete (Copilot)

- [x] Correct and verify the localized full-palette message.
- [x] Replace the palette and its localized color choices.
- [x] Verify palette separation and category assignment with local JVM tests.
- [x] Manually verify the color picker and adjacent bottle bands on a device.
