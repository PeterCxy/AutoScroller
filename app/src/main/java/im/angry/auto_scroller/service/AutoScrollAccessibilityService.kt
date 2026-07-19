package im.angry.auto_scroller.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Path
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import im.angry.auto_scroller.AutoScrollerApplication
import im.angry.auto_scroller.overlay.Command
import im.angry.auto_scroller.overlay.FloatingButtonController
import im.angry.auto_scroller.overlay.FloatingButtonManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("AccessibilityPolicy")
class AutoScrollAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var floatingButtonManager: FloatingButtonManager? = null
    private var scrollJob: Job? = null
    val isScrollingActive = MutableStateFlow(false)

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility service connected")

        floatingButtonManager = FloatingButtonManager(
            context = this,
            scope = scope,
            isActive = isScrollingActive,
            onToggle = {
                isScrollingActive.value = !isScrollingActive.value
                Log.d(TAG, "Scrolling toggled: ${isScrollingActive.value}")
            }
        )

        FloatingButtonController.collectCommands(scope) { command ->
            when (command) {
                Command.Show -> {
                    floatingButtonManager?.show()
                    FloatingButtonController.setVisible(true)
                }
                Command.Hide -> {
                    floatingButtonManager?.hide()
                    FloatingButtonController.setVisible(false)
                }
                Command.Toggle -> {
                    if (floatingButtonManager?.isShowing() == true) {
                        floatingButtonManager?.hide()
                        FloatingButtonController.setVisible(false)
                    } else {
                        floatingButtonManager?.show()
                        FloatingButtonController.setVisible(true)
                    }
                }
            }
        }

        scope.launch {
            isScrollingActive.collect { active ->
                scrollJob?.cancel()
                if (active) {
                    scrollJob = scope.launch {
                        while (isActive) {
                            dispatchScrollGesture()
                            delay(1000.milliseconds)
                        }
                    }
                }
            }
        }
    }

    private suspend fun dispatchScrollGesture() {
        val displayMetrics = resources.displayMetrics
        val width = displayMetrics.widthPixels.toFloat()
        val height = displayMetrics.heightPixels.toFloat()
        val centerX = width / 2f
        val speed = (application as AutoScrollerApplication).preferencesRepository.scrollSpeed.first()
        // We want a coefficient for scaling speed such that increments in speed give us the most
        // granular changes in scroll speed. 0.25% of screen height is about what is barely detectable
        // on most devices.
        val distancePercent = speed * 0.25f
        val distance = height * (distancePercent / 100f)
        val startY = height * 0.5f
        val endY = startY - distance

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path,
                    0,
                    100,
                    false
                )
            )
            .build()

        dispatchGesture(
            gesture,
            null,
            null
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            stopScrolling()
        }
    }

    override fun onInterrupt() {
        Log.i(TAG, "Accessibility service interrupted")
        stopScrolling()
    }

    private fun stopScrolling() {
        if (isScrollingActive.value) {
            isScrollingActive.value = false
            scrollJob?.cancel()
            scrollJob = null
            Log.i(TAG, "Scrolling stopped due to interrupt or windows changed")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingButtonManager?.destroy()
        floatingButtonManager = null
        scrollJob?.cancel()
        scrollJob = null
        scope.cancel()
        Log.i(TAG, "Accessibility service destroyed")
    }

    companion object {
        private const val TAG = "AutoScrollService"
    }
}
