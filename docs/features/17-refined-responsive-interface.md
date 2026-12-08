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

Agent status: In progress (Copilot)

- [ ] Refine the shared visual system, bottle screen, and shelf presentation.
  Blocked on manual visual verification.
- [ ] Adapt the shelf and bottle layouts to width and text scaling.
  Blocked on manual verification at different screen and text sizes.
- [x] Redesign remaining and category annotations with clear hierarchy and
  matching band markers, retaining category tap actions.
- [ ] Refine bottle transition motion without changing lifecycle behavior.
  Blocked on manual motion verification.
- [x] Run the relevant local JVM build and tests.
- [ ] Manually verify setup, bottle, shelf, categories, and dialogs at narrow
  and wide sizes and enlarged text, including seal, unseal, and break motion.
  Blocked until the app can be checked on an Android device.
