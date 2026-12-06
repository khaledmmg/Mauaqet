package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.LocationSource
import com.example.domain.model.PrayerSettings
import com.example.domain.model.UserLocation
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mawaqit_prefs")

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val METHOD_ID = stringPreferencesKey("method_id")
    val ASR_METHOD_ID = stringPreferencesKey("asr_method_id")
    val HIGH_LAT_RULE_ID = stringPreferencesKey("high_lat_rule_id")
    val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
    val DHUHR_OFFSET = intPreferencesKey("dhuhr_offset")
    val AUTO_METHOD_FROM_GPS = booleanPreferencesKey("auto_method_from_gps")

    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val PLACE_NAME = stringPreferencesKey("place_name")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val LOCATION_SOURCE = stringPreferencesKey("location_source")
    val ACCURACY_METERS = floatPreferencesKey("accuracy_meters")
    val UPDATED_AT = longPreferencesKey("updated_at")
  }

  val settingsFlow: Flow<PrayerSettings> =
    context.dataStore.data.map { prefs ->
      PrayerSettings(
        method = CalculationMethod.fromId(prefs[Keys.METHOD_ID]),
        asrMethod = AsrJuristicMethod.fromId(prefs[Keys.ASR_METHOD_ID]),
        highLatitudeRule = HighLatitudeRule.fromId(prefs[Keys.HIGH_LAT_RULE_ID]),
        use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
        dhuhrOffsetMinutes = prefs[Keys.DHUHR_OFFSET] ?: 1,
        autoMethodFromGps = prefs[Keys.AUTO_METHOD_FROM_GPS] ?: true,
      )
    }

  val locationFlow: Flow<UserLocation> =
    context.dataStore.data.map { prefs ->
      val sourceName = prefs[Keys.LOCATION_SOURCE]
      val source =
        runCatching { sourceName?.let { LocationSource.valueOf(it) } }.getOrNull()
          ?: LocationSource.NONE
      if (source == LocationSource.NONE) {
        UserLocation()
      } else {
        UserLocation(
          latitude = prefs[Keys.LATITUDE] ?: 0.0,
          longitude = prefs[Keys.LONGITUDE] ?: 0.0,
          placeName = prefs[Keys.PLACE_NAME] ?: "",
          timezoneId = prefs[Keys.TIMEZONE_ID] ?: TimeZone.getDefault().id,
          source = source,
          accuracyMeters = prefs[Keys.ACCURACY_METERS],
          updatedAtMillis = prefs[Keys.UPDATED_AT],
        )
      }
    }

  suspend fun updateCalculationMethod(method: CalculationMethod, disableAuto: Boolean = true) {
    context.dataStore.edit { prefs ->
      prefs[Keys.METHOD_ID] = method.id
      if (disableAuto) {
        prefs[Keys.AUTO_METHOD_FROM_GPS] = false
      }
    }
  }

  suspend fun updateAutoMethodFromGps(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.AUTO_METHOD_FROM_GPS] = enabled }
  }

  suspend fun updateAsrMethod(asrMethod: AsrJuristicMethod) {
    context.dataStore.edit { prefs -> prefs[Keys.ASR_METHOD_ID] = asrMethod.id }
  }

  suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
    context.dataStore.edit { prefs -> prefs[Keys.HIGH_LAT_RULE_ID] = rule.id }
  }

  suspend fun updateUse24HourFormat(use24Hour: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.USE_24_HOUR] = use24Hour }
  }

  suspend fun updateDhuhrOffsetMinutes(offset: Int) {
    context.dataStore.edit { prefs -> prefs[Keys.DHUHR_OFFSET] = offset.coerceIn(0, 10) }
  }

  suspend fun saveLocation(location: UserLocation) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LATITUDE] = location.latitude
      prefs[Keys.LONGITUDE] = location.longitude
      prefs[Keys.PLACE_NAME] = location.placeName
      prefs[Keys.TIMEZONE_ID] = location.timezoneId
      prefs[Keys.LOCATION_SOURCE] = location.source.name
      if (location.accuracyMeters != null) {
        prefs[Keys.ACCURACY_METERS] = location.accuracyMeters
      } else {
        prefs.remove(Keys.ACCURACY_METERS)
      }
      if (location.updatedAtMillis != null) {
        prefs[Keys.UPDATED_AT] = location.updatedAtMillis
      }
    }
  }
}
