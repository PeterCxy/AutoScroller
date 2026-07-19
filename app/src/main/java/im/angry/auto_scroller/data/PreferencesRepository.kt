package im.angry.auto_scroller.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

object PreferencesRepository {
    private val KEY_BUTTON_X = doublePreferencesKey("floating_button_x")
    private val KEY_BUTTON_Y = doublePreferencesKey("floating_button_y")
    private val KEY_SCROLL_SPEED = intPreferencesKey("scroll_speed")
    private val KEY_KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")

    fun getButtonPosition(context: Context): Flow<Pair<Double, Double>> =
        context.dataStore.data.map { prefs ->
            val x = prefs[KEY_BUTTON_X] ?: 0.0
            val y = prefs[KEY_BUTTON_Y] ?: 0.0
            x to y
        }

    suspend fun setButtonPosition(context: Context, x: Double, y: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BUTTON_X] = x
            prefs[KEY_BUTTON_Y] = y
        }
    }

    fun getScrollSpeed(context: Context): Flow<Int> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_SCROLL_SPEED] ?: 20
        }

    suspend fun setScrollSpeed(context: Context, speed: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SCROLL_SPEED] = speed
        }
    }

    fun getKeepScreenOn(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_KEEP_SCREEN_ON] ?: true
        }

    suspend fun setKeepScreenOn(context: Context, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_KEEP_SCREEN_ON] = enabled
        }
    }
}
