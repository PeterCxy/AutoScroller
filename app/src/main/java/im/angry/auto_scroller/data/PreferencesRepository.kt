package im.angry.auto_scroller.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class PreferencesRepository(private val context: Context) {
    val buttonPosition: Flow<Pair<Double, Double>> = context.dataStore.data.map { prefs ->
        val x = prefs[KEY_BUTTON_X] ?: 0.0
        val y = prefs[KEY_BUTTON_Y] ?: 0.0
        x to y
    }

    val scrollSpeed: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_SCROLL_SPEED] ?: 20
    }

    val keepScreenOn: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_KEEP_SCREEN_ON] ?: true
    }

    suspend fun setButtonPosition(x: Double, y: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BUTTON_X] = x
            prefs[KEY_BUTTON_Y] = y
        }
    }

    suspend fun setScrollSpeed(speed: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SCROLL_SPEED] = speed
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_KEEP_SCREEN_ON] = enabled
        }
    }

    companion object {
        private val KEY_BUTTON_X = doublePreferencesKey("floating_button_x")
        private val KEY_BUTTON_Y = doublePreferencesKey("floating_button_y")
        private val KEY_SCROLL_SPEED = intPreferencesKey("scroll_speed")
        private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }
}
