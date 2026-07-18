package im.angry.auto_scroller.service

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import im.angry.auto_scroller.overlay.Command
import im.angry.auto_scroller.overlay.FloatingButtonController
import im.angry.auto_scroller.overlay.FloatingButtonManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AutoScrollAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var floatingButtonManager: FloatingButtonManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Accessibility service connected")
        floatingButtonManager = FloatingButtonManager(
            context = this,
            onToggle = {
                // TODO: Wire to scroll controller in Phase 4
                Log.d(TAG, "Floating button toggled")
            },
            onDragStart = {
                // No-op for now
            },
            onDrag = { x, y ->
                floatingButtonManager?.updatePosition(x, y)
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
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No-op for now. Scroll logic will be added in Phase 4.
    }

    override fun onInterrupt() {
        Log.i(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingButtonManager?.destroy()
        floatingButtonManager = null
        Log.i(TAG, "Accessibility service destroyed")
    }

    companion object {
        private const val TAG = "AutoScrollService"
    }
}
