package im.angry.auto_scroller.overlay

import im.angry.auto_scroller.data.PreferencesRepository
import kotlinx.coroutines.flow.first
import android.content.Context
import android.os.Vibrator
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.core.view.updateLayoutParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FloatingButtonManager(
    private val context: Context,
    private val onToggle: () -> Unit
) {
    private var overlayView: OverlayViewWrapper? = null
    private var windowManager: WindowManager? = null
    private var isShowing = false
    private var isActive = false
    private var buttonX = 0f
    private var buttonY = 0f
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val vibrator: Vibrator by lazy {
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    suspend fun show() {
        if (isShowing) return

        val savedPosition = PreferencesRepository.getButtonPosition(context).first()
        buttonX = savedPosition.first.toFloat()
        buttonY = savedPosition.second.toFloat()

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        this.windowManager = windowManager

        val overlayView = OverlayViewWrapper(context) {
            if (this.overlayView == overlayView) {
                this.overlayView = null
                this.windowManager = null
                isShowing = false
            }
        }
        this.overlayView = overlayView

        overlayView.setContent {
            FloatingButtonContent(
                isActive = isActive,
                onToggle = onToggle,
                onDrag = { deltaX, deltaY ->
                    buttonX += deltaX
                    buttonY += deltaY
                    val params = overlayView.layoutParams as WindowManager.LayoutParams
                    params.x = buttonX.toInt()
                    params.y = buttonY.toInt()
                    windowManager.updateViewLayout(overlayView, params)
                },
                onDragStart = {
                    vibrator.vibrate(
                        android.os.VibrationEffect.createOneShot(50, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                },
                onDragEnd = {
                    scope.launch {
                        PreferencesRepository.setButtonPosition(
                            context,
                            buttonX.toDouble(),
                            buttonY.toDouble()
                        )
                    }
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

        windowManager.addView(overlayView, layoutParams)
        overlayView.resume()
        isShowing = true
    }

    fun hide() {
        if (!isShowing) return
        overlayView?.let {
            it.destroy()
            windowManager?.removeView(it)
        }
        overlayView = null
        windowManager = null
        isShowing = false
    }

    fun setActive(active: Boolean) {
        isActive = active
    }

    fun isShowing(): Boolean = isShowing

    fun destroy() {
        hide()
    }
}
