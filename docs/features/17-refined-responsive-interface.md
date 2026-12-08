# 17 Refined Responsive Interface

## Description

Build on features 05, 08, 12, and 16 with a more sophisticated, responsive
interface and restrained motion while preserving the illustrated bottle,
mint-light identity, category colors, and existing interactions.

## EARS requirements

- The app shall use a cohesive visual hierarchy, restrained accents, and
  consistent typography and controls across its screens and dialogs.
- The bottle screen shall retain its hand-drawn bottle and readable category
  labels alongside it, including on narrow screens and with enlarged text.
- The remaining amount shall be visually prominent; category labels shall use
  color markers matched to short marks at visible bands rather than overlapping
  connector lines.
- The shelf shall adjust its column count to available width and text size
  without horizontal scrolling or obscuring its labels.
- Sealing, unsealing, and breaking shall retain their existing visual feedback
  with short, restrained motion.
- The interface shall remain usable on small and large screens and with
  enlarged text.

## Tasks

Agent status: Complete (Copilot)

- [x] Refine the shared visual system, bottle screen, and shelf presentation.
- [x] Separate transaction-popup presentation from the bottle screen and remove
  unused bottle-screen UI code.
- [x] Adapt the shelf and bottle layouts to width and text scaling.
- [x] Redesign remaining and category annotations with clear hierarchy and
  matching band markers, retaining category tap actions.
- [x] Refine bottle transition motion without changing lifecycle behavior.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify bottle, shelf, categories, and dialogs at narrow and wide
  sizes and enlarged text, including seal, unseal, and break motion.
- [x] Manually verify the first-run setup screen on a clean app install.
