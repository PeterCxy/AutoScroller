package im.angry.auto_scroller.overlay

import android.content.Context
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import im.angry.auto_scroller.ui.theme.AutoScrollerTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.core.content.getSystemService
import im.angry.auto_scroller.AutoScrollerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FloatingButtonManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val isActive: Flow<Boolean>,
    private val onToggle: () -> Unit
) {
    private val preferencesRepository = (context.applicationContext as AutoScrollerApplication).preferencesRepository
    private var overlayView: OverlayViewWrapper? = null
    private var windowManager: WindowManager? = null
    private var isShowing = false
    private var buttonX = 0f
    private var buttonY = 0f
    private val vibrator: Vibrator by lazy {
        context.getSystemService<VibratorManager>()!!.defaultVibrator
    }

    suspend fun show() {
        if (isShowing) return
        val (savedX, savedY) = preferencesRepository.buttonPosition.first()
        buttonX = savedX.toFloat()
        buttonY = savedY.toFloat()

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        this.windowManager = windowManager

        val overlayView = OverlayViewWrapper(context) {
            this.overlayView = null
            this.windowManager = null
            isShowing = false
        }
        this.overlayView = overlayView

        val keepScreenOn = preferencesRepository.keepScreenOn.first()

        overlayView.setContent {
            AutoScrollerTheme {
                Surface(color = Color.Transparent) {
                    FloatingButtonContent(
                        isActive = isActive,
                        speed = preferencesRepository.scrollSpeed,
                        onToggle = onToggle,
                        onDrag = { deltaX, deltaY ->
                            buttonX += deltaX
                            buttonY += deltaY
                            val params = overlayView.layoutParams as WindowManager.LayoutParams
                            params.x = buttonX.toInt()
                            params.y = buttonY.toInt()
                            windowManager.updateViewLayout(overlayView, params)
                        },
                        onFlingHide = {
                            scope.launch {
                                FloatingButtonController.send(Command.Hide)
                            }
                        },
                        onDragStart = {
                            vibrator.vibrate(
                                android.os.VibrationEffect.createOneShot(
                                    50,
                                    android.os.VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                        },
                        onDragEnd = {
                            scope.launch {
                                preferencesRepository.setButtonPosition(
                                    buttonX.toDouble(),
                                    buttonY.toDouble()
                                )
                            }
                        },
                        onSpeedChange = { newSpeed ->
                            scope.launch {
                                preferencesRepository.setScrollSpeed(newSpeed)
                            }
                            vibrator.vibrate(
                                android.os.VibrationEffect.createOneShot(
                                    10,
                                    android.os.VibrationEffect.EFFECT_TICK
                                )
                            )
                        },
                        modifier = androidx.compose.ui.Modifier
                            .size(80.dp)
                            .padding(16.dp)
                    )
                }
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or if (keepScreenOn) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0,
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

    fun isShowing(): Boolean = isShowing

    fun destroy() {
        hide()
    }
}
