package im.angry.auto_scroller.overlay

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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

    val backgroundColor = if (isActiveState) {
        ComposeColor(Color.parseColor("#6200EE"))
    } else {
        ComposeColor(Color.parseColor("#BDBDBD"))
    }

    Box(
        modifier = modifier
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(backgroundColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        isDragging = true
                        onDragStart?.invoke()
                    },
                    onPress = {
                        try {
                            awaitRelease()
                            if (!isDragging) {
                                onToggle()
                            }
                        } catch (e: Exception) {
                            // Gesture was cancelled (e.g. by a long press drag)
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
    )
}
