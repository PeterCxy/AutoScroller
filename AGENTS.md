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
- ✅ **Phase 1**: Project setup (Compose, dependencies)
- ✅ **Phase 2**: MainActivity + Accessibility Service setup flow (enable service, show status)
- ✅ **Phase 3**: Floating overlay button (show/hide, drag with position persistence, tap toggle, haptic feedback, icons)
- ✅ **Phase 4**: Accessibility Service scroll logic (tuned `dispatchGesture` loop, speed preference wired)
- ✅ **Phase 5**: Speed controls (DataStore-backed 1–100 integer, editable in MainActivity and via floating button drag gesture)
- ✅ **Phase 6**: Fling-to-hide (fast flick in drag mode dismisses the floating button without opening the app)

## Key Files
- `app/src/main/java/im/angry/auto_scroller/MainActivity.kt` - Entry point with Compose UI for enabling service
- `app/src/main/java/im/angry/auto_scroller/service/AutoScrollAccessibilityService.kt` - Core accessibility service with tuned scroll loop and speed preference
- `app/src/main/AndroidManifest.xml` - App manifest with service declaration
- `app/src/main/res/xml/accessibilityservice.xml` - Service configuration
- `app/build.gradle.kts` - Module build config with Compose enabled
- `gradle/libs.versions.toml` - Version catalog with latest stable dependencies

## Architecture (High-Level)

```
im.angry.auto_scroller/
├── MainActivity.kt                 # Entry point, Compose UI
├── data/
│   └── PreferencesRepository.kt    # DataStore for settings
├── service/
│   └── AutoScrollAccessibilityService.kt  # Core accessibility service
├── overlay/
│   ├── FloatingButtonController.kt # Singleton state/command hub
│   ├── FloatingButtonManager.kt   # WindowManager overlay controller
│   ├── FloatingButtonContent.kt   # Compose UI for floating button
│   └── OverlayViewWrapper.kt      # LifecycleOwner wrapper for ComposeView in WindowManager
└── (no scrolling/ or util/ packages yet - scroll logic lives directly in the service)
```

### Communication Pattern
- `FloatingButtonController` (singleton in `overlay` package) uses `StateFlow` + `SharedFlow`
- Activity **observes** state and **emits** commands
- Service **collects** commands and updates the overlay

## Key Technical Concepts
1. **AccessibilityService** - The backbone. Uses `dispatchGesture()` with tuned parameters (900ms stroke, 1s interval) to perform reliable scroll gestures.
2. **TYPE_APPLICATION_OVERLAY** - Window type for the floating button (requires `SYSTEM_ALERT_WINDOW`).
3. **OverlayViewWrapper** - Custom `FrameLayout` implementing `LifecycleOwner`, `ViewModelStoreOwner`, `SavedStateRegistryOwner` so `ComposeView` works inside `WindowManager`.
4. **Gesture Detection** - Tap to toggle scroll; long-press + drag to reposition (with haptic); long-press + flick to hide; drag end saves position (skipped on fling-to-hide).
5. **Speed Adjustment** - Drag up/down on button (after 40dp dead zone) to change speed; shows speed as text during adjustment; 10ms vibrator pulse on change.
6. **Speed Preference** - Integer 1–100 stored in DataStore; each increment = 0.1% of screen height per gesture.
7. **Adaptive Delay** - Swipes smaller than 2% of screen height are not detectable by the system, so the physical swipe is capped at 2% and the inter-gesture delay is scaled up proportionally to keep effective scroll speed consistent. `dispatchScrollGesture()` returns the computed delay.
8. **FloatingButtonController** - Singleton with `StateFlow` (visibility) + `SharedFlow` (commands) for Activity↔Service IPC.
9. **Fling-to-Hide** - Fast flick (≥50 ms, ≥100 px, ≥1.5 px/ms avg velocity) in drag mode hides the button without persisting the new position.

## Implementation Guidelines
- Keep `AccessibilityService` responsive; offload work to coroutines.
- Use `CoroutineScope(SupervisorJob() + Dispatchers.Main)` in service.
- Floating button should be lightweight; avoid heavy recompositions.
- Always test on real devices or emulators with API 31+.
- Update this file (`AGENTS.md`) if you add new packages, change architecture, or make significant decisions.
- **Critical**: Don't implement scroll gesture logic until the floating overlay button exists and can be shown over other apps.
- Use `FloatingButtonController` singleton for all Activity ↔ Service communication (no binding).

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
