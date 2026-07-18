package im.angry.auto_scroller.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

object PreferencesRepository {
    private val KEY_BUTTON_X = doublePreferencesKey("floating_button_x")
    private val KEY_BUTTON_Y = doublePreferencesKey("floating_button_y")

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
}
