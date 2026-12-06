# 11 Bottle Interaction Polish

## Description

Polish month selection feedback and shelf wording, and let users break a
sealed bottle directly without first unsealing it. This follow-up extends
features 07 and 08.

## EARS requirements

- When the user selects a month with no bottle, the system shall ask for
  confirmation before creating a bottle for that month.
- If the user cancels bottle creation, the system shall create no bottle and
  leave the current selection unchanged.
- When the month/year picker selects an existing bottle, the system shall not
  show the creation confirmation dialog.
- The shelf shall describe an unsealed bottle as active, not open; the label
  shall be localized in supported languages.
- The settings menu shall offer the break action for the selected bottle
  whether it is open or sealed.
- When the user breaks a sealed bottle, the system shall require explicit
  confirmation and permanently delete that bottle and its transactions without
  requiring the user to unseal it first.
- Breaking a bottle shall retain the existing selection, deletion animation,
  and post-deletion navigation behavior.

## Tasks

Agent status: Complete (Copilot)

- [x] Ask for localized confirmation before creating a bottle from the
  month/year picker; canceling must not create one.
- [x] Replace the shelf's open-state wording with a friendly localized active
  label.
- [x] Allow a sealed bottle to be broken directly, preserving confirmation,
  animation, and post-deletion selection behavior.
- [x] Update and run the relevant local JVM tests for month selection and
  deleting open and sealed bottles.
- [x] Manually verify the three updated UI interactions on an Android device.
