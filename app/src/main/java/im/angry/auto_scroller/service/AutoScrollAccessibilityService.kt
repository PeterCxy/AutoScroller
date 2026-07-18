package im.angry.auto_scroller.service

import android.accessibilityservice.AccessibilityService
import android.os.Binder
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import im.angry.auto_scroller.overlay.FloatingButtonManager

class AutoScrollAccessibilityService : AccessibilityService() {
    private val binder = LocalBinder()
    private var floatingButtonManager: FloatingButtonManager? = null

    inner class LocalBinder : Binder() {
        fun getService(): AutoScrollAccessibilityService = this@AutoScrollAccessibilityService
    }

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

    fun showFloatingButton() {
        floatingButtonManager?.show()
    }

    fun hideFloatingButton() {
        floatingButtonManager?.hide()
    }

    fun isFloatingButtonShowing(): Boolean {
        return floatingButtonManager?.isShowing() ?: false
    }

    companion object {
        private const val TAG = "AutoScrollService"
    }
}
