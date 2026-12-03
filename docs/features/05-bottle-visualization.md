# 05 Bottle Visualization

## Description

Render the home bottle as a proportional, labeled Canvas illustration and
derive a playful overflow state without using chart libraries.

## EARS requirements

- The bottle screen shall show colored bands proportional to each category’s
  spending divided by bottle capacity.
- The bottle screen shall show every category name and euro total beside the
  bottle with leader lines.
- The bottle screen shall show remaining money as air above the liquid.
- If spending exceeds capacity, the system shall show a cracked bottle,
  capped foam and drips, a crack leak, and a puddle.
- When capacity increases enough to remove overflow, the system shall render
  the normal uncracked state.
- The system shall keep labels readable without relying on color alone.

## Tasks

Agent status: Unassigned

- [ ] Implement pure layer-height and overflow geometry functions.
- [ ] Draw the bottle, bands, air gap, labels, leader lines, and puddle.
- [ ] Add tap targets for the bottle, bands, and labels.
- [ ] Add unit tests for zero, one, many, extreme, and overflowing values.

