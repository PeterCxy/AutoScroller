package im.angry.auto_scroller.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import im.angry.auto_scroller.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow

// Fling-to-hide velocity thresholds (drag mode only)
private const val FLING_VELOCITY_THRESHOLD_PX_PER_MS = 1.5f
private const val MIN_FLING_DURATION_MS = 50L
private const val MIN_FLING_DISTANCE_PX = 100f

@Composable
fun FloatingButtonContent(
    modifier: Modifier = Modifier,
    isActive: Flow<Boolean>,
    speed: Flow<Int>,
    onToggle: () -> Unit,
    onDrag: (deltaX: Float, deltaY: Float) -> Unit,
    onDragStart: (() -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onFlingHide: (() -> Unit)? = null,
    onSpeedChange: (Int) -> Unit
) {
    val isActiveState by isActive.collectAsState(initial = false)
    val currentSpeed by speed.collectAsState(initial = 20)
    var isDragging by remember { mutableStateOf(false) }
    var isSpeedAdjusting by remember { mutableStateOf(false) }
    var cumulativeDyDp by remember { mutableFloatStateOf(0f) }
    var speedAdjustStartY by remember { mutableFloatStateOf(0f) }
    var speedAdjustStartSpeed by remember { mutableIntStateOf(currentSpeed) }

    // Fling-to-hide tracking (drag mode only)
    var dragStartTimeMs by remember { mutableLongStateOf(0L) }
    var dragTotalDistancePx by remember { mutableFloatStateOf(0f) }

    val iconRes = when {
        isSpeedAdjusting -> 0
        isDragging -> R.drawable.ic_drag_pan
        isActiveState -> R.drawable.ic_pause
        else -> R.drawable.ic_play_arrow
    }

    val density = LocalDensity.current
    val deadZoneDp = 40f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        if (!isActiveState) {
                            isDragging = true
                            onDragStart?.invoke()
                        }
                    },
                    onPress = {
                        try {
                            awaitRelease()
                            if (!isDragging && !isSpeedAdjusting) {
                                onToggle()
                            }
                        } catch (_: Exception) {
                            // Gesture was cancelled
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        cumulativeDyDp = 0f
                        speedAdjustStartY = 0f
                        speedAdjustStartSpeed = currentSpeed
                        dragStartTimeMs = System.currentTimeMillis()
                        dragTotalDistancePx = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dragAmountDp = with(density) { dragAmount.y.toDp().value }
                        cumulativeDyDp += dragAmountDp

                        // Track distance for fling detection (drag mode only)
                        if (isDragging) {
                            val distancePx = max(abs(dragAmount.x), abs(dragAmount.y))
                            dragTotalDistancePx += distancePx
                            onDrag(dragAmount.x, dragAmount.y)
                        } else if (!isSpeedAdjusting) {
                            if (abs(cumulativeDyDp) > deadZoneDp) {
                                isSpeedAdjusting = true
                                speedAdjustStartY = cumulativeDyDp
                                speedAdjustStartSpeed = currentSpeed
                            }
                        } else {
                            val totalDeltaDp = cumulativeDyDp - speedAdjustStartY
                            val speedDelta = (-totalDeltaDp).roundToInt()
                            val newSpeed = (speedAdjustStartSpeed + speedDelta).coerceIn(1, 100)
                            onSpeedChange(newSpeed)
                        }
                    },
                    onDragEnd = {
                        if (isDragging) {
                            val durationMs = System.currentTimeMillis() - dragStartTimeMs
                            val avgVelocity = if (durationMs > 0)
                                dragTotalDistancePx / durationMs
                            else
                                0f

                            val shouldHide = durationMs >= MIN_FLING_DURATION_MS &&
                                dragTotalDistancePx >= MIN_FLING_DISTANCE_PX &&
                                avgVelocity >= FLING_VELOCITY_THRESHOLD_PX_PER_MS

                            if (shouldHide) {
                                onFlingHide?.invoke()
                            } else {
                                onDragEnd?.invoke()
                            }

                            isDragging = false
                        } else if (isSpeedAdjusting) {
                            isSpeedAdjusting = false
                        }
                    },
                    onDragCancel = {
                        if (isDragging) {
                            isDragging = false
                        } else if (isSpeedAdjusting) {
                            isSpeedAdjusting = false
                        }
                    }
                )
            }
    ) {
        if (isSpeedAdjusting) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Text(
                    text = currentSpeed.toString(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            androidx.compose.foundation.Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}
