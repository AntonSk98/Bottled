# 05 Bottle Visualization

## Description

Render a responsive, hand-drawn-style bottle with used-category labels and
derive a playful overflow state without using chart libraries.

## EARS requirements

- The bottle screen shall show only categories that have transactions in the
  open bottle.
- The bottle screen shall center the bottle, with used-category labels to its
  right showing each category’s name and euro total.
- The bottle screen shall show a category-color circle beside each expense
  label without marks or connector lines extending from the bottle.
- The bottle screen shall use the app's mint-green light appearance regardless
  of the device's dark-mode or dynamic-color settings.
- The bottle screen shall not show a separate expenses block below the bottle.
- The bottle screen shall show colored bands proportional to each category’s
  spending divided by bottle capacity.
- The category bands shall use the distinct category palette from feature 21.
- The bottle screen shall show remaining money as labeled air above the liquid.
- The bottle and labels shall resize and reflow for the available screen width.
- If spending exceeds capacity, the system shall show a cracked bottle,
  natural-looking capped foam and drips, a crack leak, and a puddle.
- When capacity increases enough to remove overflow, the system shall render
  the normal uncracked state.
- The system shall keep labels readable without relying on color alone.
- When the user taps the bottle, the system shall open a collapsed transactions
  popup grouped by category.
- When the user taps a category band, the system shall open the same collapsed
  popup. Category labels shall not open the popup.

## Tasks

Agent status: Complete (Copilot)

- [x] Implement pure layer-height and overflow geometry functions.
- [x] Draw the responsive bottle, bands, air gap, used-category labels, and
  overflow artwork.
- [x] Match the reference's warm light appearance and centered composition.
- [x] Add a tap target for the bottle, including its bands.
- [x] Add unit tests for zero, one, many, extreme, and overflowing values.
