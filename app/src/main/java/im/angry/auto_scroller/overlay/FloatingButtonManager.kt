package im.angry.auto_scroller.overlay

import android.content.Context
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.core.view.updateLayoutParams

class FloatingButtonManager(
    private val context: Context,
    private val onToggle: () -> Unit,
    private val onDragStart: () -> Unit,
    private val onDrag: (x: Float, y: Float) -> Unit
) {
    private var composeView: androidx.compose.ui.platform.ComposeView? = null
    private var windowManager: WindowManager? = null
    private var isShowing = false
    private var isActive = false
    private var buttonX = 0f
    private var buttonY = 0f

    fun show() {
        if (isShowing) return

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        this.windowManager = windowManager

        val composeView = androidx.compose.ui.platform.ComposeView(context)
        this.composeView = composeView

        composeView.setContent {
            FloatingButtonContent(
                isActive = isActive,
                onToggle = onToggle,
                onDragStart = onDragStart,
                onDrag = { x, y ->
                    buttonX = x
                    buttonY = y
                    onDrag(x, y)
                },
                modifier = androidx.compose.ui.Modifier
                    .size(80.dp)
                    .padding(16.dp)
            )
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT
        )

        layoutParams.gravity = Gravity.TOP or Gravity.START
        layoutParams.x = buttonX.toInt()
        layoutParams.y = buttonY.toInt()

        windowManager.addView(composeView, layoutParams)
        isShowing = true
    }

    fun hide() {
        if (!isShowing) return
        composeView?.let {
            windowManager?.removeView(it)
            composeView = null
        }
        windowManager = null
        isShowing = false
    }

    fun setActive(active: Boolean) {
        isActive = active
        // We need to update the ComposeView, but since ComposeView doesn't expose
        // direct state updates easily, we'll recreate the view or use a state holder.
        // For now, we'll just track it internally and recreate on next show.
    }

    fun updatePosition(deltaX: Float, deltaY: Float) {
        buttonX += deltaX
        buttonY += deltaY
        composeView?.updateLayoutParams<WindowManager.LayoutParams> {
            this.x = buttonX.toInt()
            this.y = buttonY.toInt()
        }
    }

    fun isShowing(): Boolean = isShowing

    fun destroy() {
        hide()
    }
}
