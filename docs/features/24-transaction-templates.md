# 24 Transaction Templates

## Description

Build on features 02, 03, 04, 06, 07, 13, and 25 to manage recurring expense
templates and apply them to matching bottles without changing sealed history.

## EARS requirements

- The settings menu shall provide access to template management.
- The system shall allow creating, editing, and deleting templates with a
  trimmed non-empty title, positive euro amount, category, start date,
  and positive whole-month interval, defaulting to one month.
- When choosing a template's start date, the system shall provide a date
  picker instead of requiring a typed date.
- While the keyboard is open in template management, the form shall use the
  available space above it without an extra navigation-bar-sized gap and
  shall remain scrollable to all fields and actions.
- A template shall match its start month and every Nth month thereafter.
- When a bottle is created, the system shall apply each matching template as a
  normal transaction dated on the template day of that month, clamped to the
  last day when needed.
- When a template is created, the system shall ask separately for each matching
  unsealed bottle whether to apply it; it shall create an expense only when
  the user agrees. Prompts shall be shown in ascending chronological bottle
  order. It shall not change sealed or nonmatching bottles.
- Editing or deleting a template shall leave its existing transactions unchanged.
- If a template references a category, the system shall prevent
  deletion and explain that the template must be removed or recategorized.
- The transactions popup shall identify generated transactions even after their
  template is edited or deleted.
- Template management and transaction markers shall use template icon and
  category color cues consistent with the rest of the transaction UI.
- Generated expenses shall follow ordinary transaction editing and deletion
  rules; transactions in sealed bottles shall remain read-only.
- If persistence fails, the system shall report the failure without claiming
  that the operation succeeded.

## Tasks

Agent status: In progress (Copilot)

- [x] Implement and test the template recurrence rule.
- [x] Implement template persistence, migration, and atomic bottle
  creation and application.
- [x] Add template management, per-bottle choices, and localized UI.
- [x] Enforce category deletion safety for template references.
- [x] Identify generated transactions in the expense popup.
- [x] Add local JVM tests for recurrence, persistence, lifecycle, and errors.
- [x] Run the relevant local JVM build and tests.
- [x] Manually verify template management, prompts, transaction identification,
  category deletion, and sealed bottles in English and German.
- [x] Correct template form keyboard insets and run the relevant JVM tests.
- [ ] Manually verify that the form uses the available space and all fields
  and actions remain reachable with the keyboard open.
  Blocker: Full field and action reachability has not been confirmed.
