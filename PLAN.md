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
│   └── PreferencesRepository.kt    # DataStore/Preferences for settings
├── service/
│   └── AutoScrollAccessibilityService.kt  # Core accessibility service
├── overlay/
│   ├── FloatingButtonController.kt # Singleton state/command hub for floating button
│   ├── FloatingButtonManager.kt   # WindowManager overlay controller
│   ├── FloatingButtonContent.kt   # Compose UI for the floating button
│   └── OverlayViewWrapper.kt      # LifecycleOwner wrapper for ComposeView in WindowManager
├── scrolling/
│   ├── ScrollController.kt        # Coordinates auto-scrolling logic
│   ├── ScrollableNodeFinder.kt    # Finds scrollable AccessibilityNodeInfos
│   └── SpeedController.kt         # Manages scroll speed state
└── util/
    ├── GestureHelper.kt           # Accessibility gesture helpers
    └── Extensions.kt              # Kotlin extensions
```

### Communication Pattern
- `FloatingButtonController` (singleton object) holds:
  - `MutableStateFlow<Boolean>` for current floating button visibility
  - `MutableSharedFlow<Command>` for toggle/show/hide commands
- Activity collects the **state** flow to render UI, and **sends** commands via the shared flow
- AccessibilityService **collects** commands and calls `FloatingButtonManager` accordingly

## Current Progress
- ✅ **Phase 1**: Project setup (Compose, dependencies)
- ✅ **Phase 2**: MainActivity + Accessibility Service setup flow (enable service, show status)
- 🔄 **Phase 3**: Floating overlay button (in progress)
- 🔲 **Phase 4**: Accessibility Service scroll logic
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

### Phase 3: Floating Overlay Button
**Files**: `overlay/FloatingButtonManager.kt`, `overlay/FloatingButtonContent.kt`

**FloatingButtonManager**:
- [x] Create a `WindowManager` overlay with `TYPE_APPLICATION_OVERLAY`
- [x] Layout params:
  - `FLAG_NOT_FOCUSABLE`
  - `FLAG_NOT_TOUCH_MODAL`
  - `FLAG_LAYOUT_IN_SCREEN`
  - `PIXEL_FORMAT_TRANSLUCENT`
- [x] Adds a `ComposeView` to the window
- [x] Handles showing/hiding the overlay
- [x] Provides callback interface for button events

**FloatingButtonContent (Compose)**:
- [x] Renders a circular button (80dp diameter)
- [x] States:
  - **Active**: Purple background
  - **Inactive**: Gray background
- [x] Shadow and elevation for visibility over any app
- [x] `Modifier.pointerInput` for gesture handling:
  - **Tap**: Toggle active/inactive state (placeholder for now)
  - **Long press + drag**: Reposition the button around the screen
- [x] Button is draggable around the screen to reposition

**MainActivity Integration**:
- [x] Bind to the accessibility service
- [x] Add "Show/Hide Floating Button" toggle in MainActivity (visible only when service is enabled)
- [x] Re-check service status when returning from Accessibility Settings
- [x] Request `SYSTEM_ALERT_WINDOW` permission when showing floating button

**Verification**: At this point you should be able to:
1. Open AutoScroller and enable the service
2. Grant overlay permission when prompted
3. Tap "Show Floating Button" from the app
4. See a purple floating button on top of other apps
5. Long-press and drag it around
6. Tap it to toggle between purple (active) and gray (inactive)

### Phase 4: Accessibility Service Scroll Logic
**Files**: `scrolling/ScrollController.kt`, `scrolling/ScrollableNodeFinder.kt`

**ScrollableNodeFinder**:
- [ ] Uses `rootInActiveWindow` to get current window hierarchy
- [ ] Traverses `AccessibilityNodeInfo` tree looking for:
  - `isScrollable = true`
  - Nodes with `ACTION_SCROLL_FORWARD` / `ACTION_SCROLL_BACKWARD`
- [ ] Returns the most relevant scrollable node (focused, or largest, or central)
- [ ] Handles RecyclerView, ScrollView, NestedScrollView, WebView, etc.

**ScrollController**:
- [ ] Manages scrolling state: idle, scrolling, paused
- [ ] Uses a `CoroutineScope` tied to the service lifecycle
- [ ] On start: repeatedly finds scrollable node and dispatches scroll gesture
- [ ] On stop: cancels the scroll coroutine
- [ ] Supports configurable delay between scrolls (speed)
- [ ] Handles API 34+ `performGlobalAction(GESTURE_SWIPE_*)` if available

**Scroll Gesture Dispatch**:
- Option A: `dispatchGesture()` with `GestureDescription`
  - Create a `Path` from top to bottom (or bottom to top) of the scrollable area
  - Use `StrokeDescription` with variable duration based on speed
- Option B: `performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)` on the target node
  - More reliable if node exposes the action
  - Less control over speed
- Recommendation: Hybrid approach - try `ACTION_SCROLL_FORWARD` first, fall back to `dispatchGesture()`

**Wiring**: Connect the floating button's "tap" event to `ScrollController.start()` / `ScrollController.stop()`.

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
3. **Phase 3**: Floating overlay button
4. **Phase 4**: Accessibility Service scroll logic
5. **Phase 5**: Speed & gesture controls
6. **Phase 6**: Edge cases and robustness
7. **Phase 7**: Permissions & manifest finalization
8. **Phase 8**: Testing and polish

## Open Questions / Decisions
- Should we use `dispatchGesture()` exclusively or also try `ACTION_SCROLL_FORWARD`? → Hybrid recommended
- Should the floating button be draggable around the screen? → Yes, add edge drag to reposition
- Should we support horizontal scroll by default or detect automatically? → Detect automatically with override
- Notification: should the service run as foreground? → Yes, required for long-running accessibility services on newer Android versions

## Notes for Implementation
- Use `CoroutineScope` with `SupervisorJob` in the service for scroll loops
- Use `Animatable` in Compose for smooth floating button animations
- Keep the floating button `ComposeView` lightweight
- The AccessibilityService runs in the background; all heavy work should be off main thread
- Use `withContext(Dispatchers.Main)` when updating Compose UI from service
- **Critical**: Don't implement scroll gesture logic until the floating overlay button exists and can be shown over other apps. Otherwise the service has nothing actionable to scroll.
