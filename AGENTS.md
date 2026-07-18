# AutoScroller Agent Guide

## Purpose
This file guides future AI agents (and human developers) working on the **AutoScroller** Android app. It points to the canonical plan, explains the current state, and documents the architecture as it evolves.

## First Step: Read the Plan
**Before making any changes to this repo, always read `PLAN.md`.** It contains the authoritative implementation plan, phase breakdown, and technical decisions for the project.

## Project Summary
- **Name**: AutoScroller
- **Package**: `im.angry.auto_scroller`
- **Goal**: Auto-scroll any scrollable content on Android using Accessibility Services
- **Key Feature**: A floating Compose button that starts/pauses scrolling and adjusts speed via gestures
- **Tech Stack**: Kotlin + Jetpack Compose + AccessibilityService

## Current State
This repo is an Android Studio template with no custom source code yet.
- `app/src/main/AndroidManifest.xml` - minimal template manifest
- `app/build.gradle.kts` - template build config
- No Kotlin source files in `app/src/main/java/` yet
- Next action: Follow PLAN.md Phase 1 to set up Compose and dependencies

## Architecture (High-Level)

```
im.angry.auto_scroller/
├── MainActivity.kt                 # Entry point, Compose UI
├── data/
│   └── PreferencesRepository.kt    # DataStore for settings
├── service/
│   └── AutoScrollAccessibilityService.kt  # Core accessibility service
├── overlay/
│   ├── FloatingButtonManager.kt   # WindowManager overlay controller
│   └── FloatingButtonContent.kt   # Compose UI for floating button
├── scrolling/
│   ├── ScrollController.kt        # Coordinates auto-scrolling
│   ├── ScrollableNodeFinder.kt    # Finds scrollable nodes
│   └── SpeedController.kt         # Manages scroll speed
└── util/
    ├── GestureHelper.kt           # Accessibility gesture helpers
    └── Extensions.kt              # Kotlin extensions
```

## Key Technical Concepts
1. **AccessibilityService** - The backbone. Uses `dispatchGesture()` to perform scroll gestures on other apps.
2. **TYPE_ACCESSIBILITY_OVERLAY** - Window type for the floating button (API 29+).
3. **Compose in Overlay** - The floating button is a `ComposeView` inside a `WindowManager` overlay.
4. **Gesture Detection** - Tap to toggle scroll, drag to adjust speed, long-press to hide.
5. **Scrollable Node Finding** - Traverses `AccessibilityNodeInfo` tree to find scrollable content.

## Implementation Guidelines
- Keep `AccessibilityService` responsive; offload work to coroutines.
- Use `CoroutineScope(SupervisorJob() + Dispatchers.Main)` in service.
- Floating button should be lightweight; avoid heavy recompositions.
- Always test on real devices or emulators with API 31+.
- Update this file (`AGENTS.md`) as architecture decisions evolve.

## Related Files
- `PLAN.md` - Detailed implementation plan and phases
- `app/build.gradle.kts` - Module-level build configuration
- `settings.gradle.kts` - Project settings
- `app/src/main/AndroidManifest.xml` - App manifest (needs service declarations)

## How to Contribute
1. Read `PLAN.md` for current phase and tasks.
2. Make changes following the architecture outlined above.
3. Update `AGENTS.md` if you add new packages, change architecture, or make significant decisions.
4. Keep `PLAN.md` updated if you complete or skip phases.
