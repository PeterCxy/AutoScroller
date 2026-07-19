package im.angry.auto_scroller

import android.app.Application
import im.angry.auto_scroller.data.PreferencesRepository

class AutoScrollerApplication : Application() {
    val preferencesRepository by lazy { PreferencesRepository(this) }
}
