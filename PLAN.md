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
7. User long-presses the floating button to hide it (it can be shown again from the notification or app)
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
- ✅ **Phase 3**: Floating overlay button (show/hide, drag, position persistence, service toggle)
- 🔄 **Phase 4**: Accessibility Service scroll logic (basic constant-speed scrolling via `dispatchGesture`)
- 🔲 **Phase 5**: Speed & gesture controls
- 🔲 **Phase 6**: Edge cases and robustness
- 🔲 **Phase 7**: Permissions & manifest finalization
- 🔲 **Phase 8**: Testing and polish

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

### Phase 4: Accessibility Service Scroll Logic 🔄 IN PROGRESS
**Files**: `service/AutoScrollAccessibilityService.kt`

**Current Implementation**:
- [x] Basic constant-speed scrolling via `dispatchGesture()`
- [x] Uses `GestureDescription` + `Path` to swipe ~1% of screen height every 100ms
- [x] `MutableStateFlow<Boolean> isScrollingActive` exposed by the service
- [x] Floating button `isActive` flow is wired directly to this state
- [x] Tap toggles `isScrollingActive.value`
- [x] Coroutine loop: `while (isActive)` checks `Job.isActive` so rapid toggles cancel old jobs cleanly
- [ ] No scrollable node finding yet - just swipes in the center of the screen

**Next Steps**:
- [ ] Detect actual scrollable node under the floating button or in focus
- [ ] Prefer `ACTION_SCROLL_FORWARD` / `ACTION_SCROLL_BACKWARD` on the node
- [ ] Fall back to `dispatchGesture()` if node doesn't support scroll actions
- [ ] Handle app switching and permission revocation

### Phase 5: Speed & Gesture Controls
**Files**: `scrolling/SpeedController.kt`, updates to `overlay/FloatingButtonContent.kt`

**SpeedController**:
- [ ] Manages current speed multiplier (e.g., 0.5x to 5x)
- [ ] Maps drag distance to speed multiplier
- [ ] Persists speed preference
- [ ] Notifies `ScrollController` of speed changes

**Floating Button Gestures**:
- [ ] **Tap**: Toggle scroll on/off (now fully functional)
- [ ] **Long press** (>500ms): Hide/close the floating button
- [ ] **Horizontal drag**: Adjust scroll speed (left = slower, right = faster)
- [ ] **Vertical drag**: Adjust scroll direction (up/down) or speed magnitude
- [ ] Show subtle visual feedback on the button (e.g., text showing "2x")
- [ ] Use `Animatable` for smooth speed transitions
- [ ] Add haptic feedback on speed change and toggle

**Direction Detection**:
- Check `scrollable` node bounds and orientation
- If `height > width`, default to vertical scroll
- If `width > height`, default to horizontal scroll
- Allow user override

### Phase 6: Edge Cases & Robustness
- [ ] Handle app switching - if target app closes or becomes inaccessible, pause scrolling
- [ ] Handle permission revocation - detect when service is disabled
- [ ] Handle overlay removal by system - re-show if needed
- [ ] Battery optimization - use efficient timing (Handler or coroutines with delays)
- [ ] Accessibility service timeout - keep service responsive
- [ ] Multiple scrollable areas - pick the one under the floating button or most recently focused
- [ ] Secure (locked) screens - should not scroll
- [ ] Service runs as foreground with notification on newer Android versions

### Phase 7: Permissions & Manifest Finalization
**AndroidManifest.xml** additions:
- [ ] `<service>` for `AutoScrollAccessibilityService`
  - `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`
  - `<meta-data android:name="android.accessibilityservice" android:resource="@xml/accessibilityservice"/>`
- [x] Create `res/xml/accessibilityservice.xml`:
  - Configure `canRetrieveWindowContent`, `canPerformGestures`, `accessibilityFlags`
  - Set `notificationTimeout` and other service properties
- [ ] `POST_NOTIFICATIONS` permission (for foreground notification)
- [ ] `SYSTEM_ALERT_WINDOW` permission (if using `TYPE_APPLICATION_OVERLAY` fallback)

### Phase 8: Testing & Polish
- [ ] Test on various apps: Chrome, Play Store, Settings, social media apps
- [ ] Test RecyclerView scrolling
- [ ] Test WebView scrolling
- [ ] Test horizontal scrolling (e.g., carousels)
- [ ] Test floating button interaction over different app backgrounds
- [ ] Test gesture sensitivity and responsiveness
- [ ] Add onboarding screen explaining the feature
- [ ] Polish animations and transitions

## Implementation Order (Revised)
1. ~~Phase 1~~: Project setup (Compose, dependencies) ✅
2. ~~Phase 2~~: MainActivity + Accessibility Service setup flow ✅
3. ~~Phase 3~~: Floating overlay button ✅
4. **Phase 4**: Accessibility Service scroll logic (in progress)
5. **Phase 5**: Speed & gesture controls
6. **Phase 6**: Edge cases and robustness
7. **Phase 7**: Permissions & manifest finalization
8. **Phase 8**: Testing and polish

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
