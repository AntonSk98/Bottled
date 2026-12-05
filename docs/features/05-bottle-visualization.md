# 05 Bottle Visualization

## Description

Render a responsive, hand-drawn-style bottle with used-category labels and
derive a playful overflow state without using chart libraries.

## EARS requirements

- The bottle screen shall show only categories that have transactions in the
  open bottle.
- The bottle screen shall center the bottle, with used-category labels to its
  right showing each category’s name, euro total, and leader line.
- The bottle screen shall use the reference's warm light appearance regardless
  of the device's dark-mode or dynamic-color settings.
- The bottle screen shall not show a separate expenses block below the bottle.
- The bottle screen shall show colored bands proportional to each category’s
  spending divided by bottle capacity.
- The bottle screen shall show remaining money as labeled air above the liquid.
- The bottle and labels shall resize and reflow for the available screen width.
- If spending exceeds capacity, the system shall show a cracked bottle,
  natural-looking capped foam and drips, a crack leak, and a puddle.
- When capacity increases enough to remove overflow, the system shall render
  the normal uncracked state.
- The system shall keep labels readable without relying on color alone.
- When the user taps the bottle, the system shall open a collapsed transactions
  popup grouped by category.
- When the user taps a category band or label, the system shall open the
  transactions popup with that category expanded.

## Tasks

Agent status: In progress (Copilot)

- [x] Implement pure layer-height and overflow geometry functions.
- [ ] Draw the responsive bottle, bands, air gap, used-category labels, leader
  lines, and overflow artwork.
  Blocker: Visual acceptance requires manual verification on an Android device.
- [ ] Match the reference's warm light appearance and centered composition.
  Blocker: The reference image is not in the repository, and visual acceptance
  still requires manual comparison.
- [ ] Add tap targets for the bottle, bands, and labels.
  Blocker: UI acceptance requires manual verification against the agreed
  interaction behavior.
- [x] Add unit tests for zero, one, many, extreme, and overflowing values.
