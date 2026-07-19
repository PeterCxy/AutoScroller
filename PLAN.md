# AutoScroller Implementation Plan

## App Overview
**AutoScroller** is an Android application that uses the Accessibility Services API to automatically scroll any scrollable content on the screen. When activated, it shows a floating button that controls scrolling behavior.

## Core User Flow
1. User installs and opens the app
2. User enables the Accessibility Service in Android Settings
3. User returns to the app and taps "Activate" (or the service auto-activates when enabled)
4. A small floating button appears on screen
5. User taps the floating button to start/pause auto-scrolling
6. User drags up/down or left/right on the floating button to adjust scroll speed
7. User long-presses + drags to reposition the button, or long-presses + flicks to hide it quickly (it can be shown again from the app)
8. User can stop the service from the app or notification

## Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Core API**: Android Accessibility Services (`AccessibilityService`)
- **Overlay**: `WindowManager` with `TYPE_ACCESSIBILITY_OVERLAY` (API 29+)
- **Target SDK**: 37
- **Min SDK**: 31 (Android 12L)
- **Build System**: Gradle with Kotlin DSL

## Architecture

```
im.angry.auto_scroller/
├── MainActivity.kt                 # Entry point, simple Compose UI
├── data/
│   └── PreferencesRepository.kt    # DataStore for settings
├── service/
│   └── AutoScrollAccessibilityService.kt  # Core accessibility service
├── overlay/
│   ├── FloatingButtonController.kt # Singleton state/command hub for floating button
│   ├── FloatingButtonManager.kt   # WindowManager overlay controller
│   ├── FloatingButtonContent.kt   # Compose UI for the floating button
│   └── OverlayViewWrapper.kt      # LifecycleOwner wrapper for ComposeView in WindowManager
└── (no scrolling/ or util/ packages yet - scroll logic lives directly in the service)
```

### Communication Pattern
- `FloatingButtonController` (singleton object) holds:
  - `MutableStateFlow<Boolean>` for current floating button visibility
  - `MutableSharedFlow<Command>` for toggle/show/hide commands
- Activity collects the **state** flow to render UI, and **sends** commands via the shared flow
- AccessibilityService **collects** commands and calls `FloatingButtonManager` accordingly

### Overlay Type
- Uses `TYPE_APPLICATION_OVERLAY` with `SYSTEM_ALERT_WINDOW` permission (not `TYPE_ACCESSIBILITY_OVERLAY`)
- `OverlayViewWrapper` provides `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner` so ComposeView works inside WindowManager

## Current Progress
- ✅ **Phase 1**: Project setup (Compose, dependencies)
- ✅ **Phase 2**: MainActivity + Accessibility Service setup flow (enable service, show status)
- ✅ **Phase 3**: Floating overlay button (show/hide, drag, position persistence, service toggle, icons)
- ✅ **Phase 4**: Accessibility Service scroll logic (`dispatchGesture` with tuned parameters, speed preference)
- ✅ **Phase 5**: Speed controls (DataStore-backed 1–100 integer, editable in MainActivity and via floating button drag gesture)
- ✅ **Phase 6**: Fling-to-hide (fast flick in drag mode dismisses the floating button without opening the app)

## Detailed Implementation Plan

### Phase 1: Project Setup & Dependencies ✅ COMPLETE
- [x] Update `app/build.gradle.kts` with Compose BOM and dependencies
- [x] Update `gradle/libs.versions.toml` with latest stable versions
- [x] Enable Compose in `android` block: `buildFeatures { compose = true }`
- [x] Add Compose compiler plugin

### Phase 2: MainActivity & Accessibility Service Setup Flow ✅ COMPLETE
**Files**: `MainActivity.kt`, `AndroidManifest.xml`, `res/xml/accessibilityservice.xml`

**MainActivity**:
- [x] Simple Compose UI showing:
  - App title and description
  - Service status indicator (Enabled / Disabled)
  - "Enable Service" button that opens Accessibility Settings
  - "Show Floating Button" toggle (initially disabled until service is enabled)

**Accessibility Service (Minimal)**:
- [x] Create `AutoScrollAccessibilityService.kt` extending `AccessibilityService`
- [x] Override `onServiceConnected()` - log and update UI state
- [x] Override `onInterrupt()` - stop scrolling if active
- [x] Declare service in `AndroidManifest.xml` with `BIND_ACCESSIBILITY_SERVICE` permission
- [x] Create `res/xml/accessibilityservice.xml` with basic configuration
- [x] At this stage the service does NOT perform any scrolling yet - it's just a placeholder so the user can enable it

**Why this order?**
The service must exist for Android to let the user enable it. But we don't implement scroll logic yet because:
1. There is no floating button to trigger scrolling
2. Without the overlay, the service would just see AutoScroller's own UI
3. We can't test the gesture dispatch without a real trigger

### Phase 3: Floating Overlay Button ✅ COMPLETE
**Files**: `overlay/FloatingButtonManager.kt`, `overlay/FloatingButtonContent.kt`, `overlay/OverlayViewWrapper.kt`, `overlay/FloatingButtonController.kt`

**OverlayViewWrapper**:
- [x] Custom `FrameLayout` implementing `LifecycleOwner`, `ViewModelStoreOwner`, `SavedStateRegistryOwner`
- [x] Hosts a `ComposeView` and provides the required tree owners so Compose works inside WindowManager
- [x] Calls `resume()` / `destroy()` to manage lifecycle manually

**FloatingButtonManager**:
- [x] Creates `WindowManager` overlay with `TYPE_APPLICATION_OVERLAY`
- [x] Layout params: `FLAG_NOT_FOCUSABLE`, `FLAG_NOT_TOUCH_MODAL`, `FLAG_LAYOUT_IN_SCREEN`, `PIXEL_FORMAT_TRANSLUCENT`
- [x] Uses `OverlayViewWrapper` as the root view
- [x] Accepts `isActive: Flow<Boolean>` so Compose can reactively update button color
- [x] Handles showing/hiding the overlay
- [x] Handles drag repositioning via `windowManager.updateViewLayout()`
- [x] Persists position to DataStore on drag end
- [x] Restores last saved position on `show()`
- [x] Triggers haptic feedback on long-press-to-drag

**FloatingButtonContent (Compose)**:
- [x] Renders a circular button (80dp diameter)
- [x] Active = purple, inactive = gray
- [x] Shadow and elevation
- [x] Gesture handling via `pointerInput`:
  - **Tap**: Calls `onToggle`
  - **Long press**: Sets drag mode + calls `onDragStart` (haptic)
  - **Drag**: Calls `onDrag(deltaX, deltaY)`
  - **Drag end**: Calls `onDragEnd` (saves position)
- [x] `isActive` is a `Flow<Boolean>` collected via `collectAsState` so updates work correctly

**FloatingButtonController**:
- [x] Singleton object in `overlay` package
- [x] `MutableStateFlow<Boolean>` for visibility
- [x] `MutableSharedFlow<Command>` for commands (Show/Hide/Toggle)
- [x] Service collects commands; Activity observes visibility state

**MainActivity Integration**:
- [x] Observes service enabled state and overlay permission via `remember` state updated on `ON_RESUME`
- [x] Requests `SYSTEM_ALERT_WINDOW` permission if missing
- [x] Sends `Command.Toggle` to show/hide the floating button
- [x] No service binding (AccessibilityService.onBind is final)

**Verification**: At this point you should be able to:
1. Open AutoScroller and enable the service
2. Grant overlay permission when prompted
3. Tap "Show Floating Button" from the app
4. See a purple floating button on top of other apps
5. Long-press and drag it around (with haptic feedback)
6. Tap it to toggle between purple (active) and gray (inactive)

### Phase 4: Accessibility Service Scroll Logic ✅ COMPLETE
**Files**: `service/AutoScrollAccessibilityService.kt`

**Current Implementation**:
- [x] Constant-speed scrolling via `dispatchGesture()` with tuned parameters
- [x] Stroke duration: **900ms** (long enough for system to reliably detect swipe)
- [x] Default interval: **1000ms** between gestures; adaptively increased when swipe distance is small
- [x] Distance: `speed * 0.1f` percent of screen height per gesture (speed 1–100 from preferences)
- [x] Minimum effective swipe distance: **2%** of screen height; if the computed distance is smaller, the physical swipe is capped at 2% and the delay is scaled up proportionally so effective scroll speed stays consistent
- [x] `dispatchScrollGesture()` returns `Long` — the delay (ms) the caller should wait before the next gesture; speed is read fresh from DataStore on every call so mid-scroll speed changes take effect immediately
- [x] `MutableStateFlow<Boolean> isScrollingActive` exposed by the service
- [x] Floating button `isActive` flow is wired directly to this state
- [x] Tap toggles `isScrollingActive.value`
- [x] Coroutine loop: `while (isActive)` checks `Job.isActive` so rapid toggles cancel old jobs cleanly
- [ ] Future: detect actual scrollable node and prefer `ACTION_SCROLL_FORWARD`/`ACTION_SCROLL_BACKWARD`

### Phase 5: Speed Controls ✅ COMPLETE
**Files**: `data/PreferencesRepository.kt`, `MainActivity.kt`, `service/AutoScrollAccessibilityService.kt`, `overlay/FloatingButtonContent.kt`, `overlay/FloatingButtonManager.kt`

**Current Implementation**:
- [x] Speed is an integer 1–100 stored in DataStore (`scroll_speed` key)
- [x] Every increment of 1 = 0.1% of screen height per gesture (before the 2% minimum-distance cap)
- [x] `MainActivity` shows an `OutlinedTextField` to edit speed when service is enabled and overlay permission granted
- [x] Input filters to digits only, clamps to 1–100, persists immediately
- [x] Service reads speed fresh from DataStore on every `dispatchScrollGesture()` call
- [x] Floating button supports drag-to-adjust-speed without long-press
  - **40dp dead zone** before speed-adjust mode activates
  - Swipe **up** increments speed, swipe **down** decrements it
  - While adjusting, button shows current speed as **white text** instead of icon
  - Small **10ms vibrator pulse** on every speed change

### Phase 6: Fling-to-Hide ✅ COMPLETE
**Files**: `overlay/FloatingButtonContent.kt`, `overlay/FloatingButtonManager.kt`, `MainActivity.kt`

**Motivation**: Users needed a quick way to dismiss the floating button without opening the app. A dedicated fling gesture in drag mode provides this without conflicting with normal repositioning drags.

**Implementation**:
- [x] `FloatingButtonContent` tracks cumulative drag distance (px) and drag start timestamp during drag-mode gestures
- [x] On `onDragEnd`, evaluates three criteria before hiding:
  - Duration ≥ 50 ms (excludes micro-taps)
  - Total distance ≥ 100 px (excludes tiny wiggles)
  - Average velocity ≥ 1.5 px/ms (~1.5× screen-height/sec on 1080p)
- [x] When criteria are met, fires `onFlingHide` callback instead of `onDragEnd` — so position is **not** saved to DataStore
- [x] `FloatingButtonManager` passes `onFlingHide` lambda that sends `Command.Hide` via `FloatingButtonController`
- [x] `MainActivity` tips text updated to document the new gesture: "Long-press + flick to hide • Long-press + drag to move • Swipe up/down to adjust speed • Tap to start/stop"


## Open Questions / Decisions
- Should we use `dispatchGesture()` exclusively or also try `ACTION_SCROLL_FORWARD`? → Hybrid recommended
- Should the floating button be draggable around the screen? → Yes, implemented with haptic feedback on long-press
- Should we support horizontal scroll by default or detect automatically? → Detect automatically with override
- Notification: should the service run as foreground? → Yes, required for long-running accessibility services on newer Android versions
- Overlay type: using `TYPE_APPLICATION_OVERLAY` (not `TYPE_ACCESSIBILITY_OVERLAY`) with `SYSTEM_ALERT_WINDOW` permission

## Notes for Implementation
- Use `CoroutineScope` with `SupervisorJob` in the service for scroll loops
- Use `Animatable` in Compose for smooth floating button animations
- Keep the floating button `ComposeView` lightweight
- The AccessibilityService runs in the background; all heavy work should be off main thread
- Use `withContext(Dispatchers.Main)` when updating Compose UI from service
- **Critical**: Don't implement scroll gesture logic until the floating overlay button exists and can be shown over other apps. Otherwise the service has nothing actionable to scroll.
