package im.angry.auto_scroller.overlay

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

object FloatingButtonController {
    private val _isVisible = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isVisible: StateFlow<Boolean> = _isVisible.asStateFlow()

    private val _commands = MutableSharedFlow<Command>(extraBufferCapacity = 1)

    suspend fun send(command: Command) {
        _commands.emit(command)
    }

    fun collectCommands(scope: CoroutineScope, handler: suspend (Command) -> Unit) {
        scope.launch {
            _commands.collectLatest { handler(it) }
        }
    }

    fun setVisible(visible: Boolean) {
        _isVisible.value = visible
    }
}

sealed class Command {
    object Show : Command()
    object Hide : Command()
    object Toggle : Command()
}
