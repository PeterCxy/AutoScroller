package im.angry.auto_scroller.overlay

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import im.angry.auto_scroller.R
import kotlinx.coroutines.flow.Flow

@Composable
fun FloatingButtonContent(
    isActive: Flow<Boolean>,
    onToggle: () -> Unit,
    onDrag: (deltaX: Float, deltaY: Float) -> Unit,
    onDragStart: (() -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isActiveState by isActive.collectAsState(initial = false)
    var isDragging by remember { mutableStateOf(false) }

    val iconRes = when {
        isDragging -> R.drawable.ic_drag_pan
        isActiveState -> R.drawable.ic_pause
        else -> R.drawable.ic_play_arrow
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(ComposeColor(Color.parseColor("#6200EE")))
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
                            if (!isDragging) {
                                onToggle()
                            }
                        } catch (e: Exception) {
                            // Gesture was cancelled
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        if (isDragging) {
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        onDragEnd?.invoke()
                    }
                )
            }
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(40.dp)
        )
    }
}
