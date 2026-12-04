# 01 Project Foundation

## Description

Establish the offline Android application structure, shared domain types,
money conventions, string resources, and test baseline.

## EARS requirements

- The system shall use Kotlin, Jetpack Compose, Material 3, Room, Coroutines,
  Flow, ViewModel, and a repository without a DI framework.
- The system shall represent all monetary values as integer euro cents in
  `Long`.
- The system shall keep UI drawing, domain calculations, and persistence in
  separate layers.
- The system shall provide English and German string resources and fall back
  to English when the device locale is unsupported.
- The system shall not request network access or add network-capable services.

## Tasks

Agent status: Complete (Copilot)

- [x] Define shared domain value types and money formatting at the UI edge.
- [x] Configure Room, KSP, Coroutines, and lifecycle dependencies through the
  version catalog.
- [x] Create string-resource structure for English and German.
- [x] Add baseline local-JVM test helpers and verify a clean debug build.
