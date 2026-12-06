package com.example.domain.model

enum class CalculationMethod(
  val id: String,
  val displayName: String,
  val shortName: String,
  val regionHint: String,
  val fajrAngle: Double,
  val ishaAngle: Double,
  val ishaIntervalMinutes: Int? = null,
  val maghribAngle: Double? = null,
) {
  MWL(
    id = "MWL",
    displayName = "Muslim World League",
    shortName = "MWL",
    regionHint = "Europe, Far East, Americas (Global Standard)",
    fajrAngle = 18.0,
    ishaAngle = 17.0,
  ),
  ISNA(
    id = "ISNA",
    displayName = "Islamic Society of North America",
    shortName = "ISNA",
    regionHint = "United States & Canada",
    fajrAngle = 15.0,
    ishaAngle = 15.0,
  ),
  EGYPT(
    id = "EGYPT",
    displayName = "Egyptian General Authority of Survey",
    shortName = "Egypt",
    regionHint = "Egypt, Africa, Syria, Lebanon",
    fajrAngle = 19.5,
    ishaAngle = 17.5,
  ),
  MAKKAH(
    id = "MAKKAH",
    displayName = "Umm Al-Qura University, Makkah",
    shortName = "Makkah",
    regionHint = "Saudi Arabia & Arabian Peninsula",
    fajrAngle = 18.5,
    ishaAngle = 0.0,
    ishaIntervalMinutes = 90,
  ),
  KARACHI(
    id = "KARACHI",
    displayName = "University of Islamic Sciences, Karachi",
    shortName = "Karachi",
    regionHint = "Pakistan, India, Bangladesh, Afghanistan",
    fajrAngle = 18.0,
    ishaAngle = 18.0,
  ),
  TEHRAN(
    id = "TEHRAN",
    displayName = "Institute of Geophysics, Tehran",
    shortName = "Tehran",
    regionHint = "Iran & surrounding regions",
    fajrAngle = 17.7,
    ishaAngle = 14.0,
    maghribAngle = 4.5,
  ),
  JAKIM(
    id = "JAKIM",
    displayName = "JAKIM / MUIS / Kemenag",
    shortName = "SE Asia",
    regionHint = "Malaysia, Singapore, Indonesia, Brunei",
    fajrAngle = 20.0,
    ishaAngle = 18.0,
  ),
  DIYANET(
    id = "DIYANET",
    displayName = "Diyanet İşleri Başkanlığı",
    shortName = "Diyanet",
    regionHint = "Turkey & Balkans",
    fajrAngle = 18.0,
    ishaAngle = 17.0,
  ),
  MOONSIGHTING(
    id = "MOONSIGHTING",
    displayName = "Moonsighting Committee Worldwide",
    shortName = "MCW",
    regionHint = "UK, High Latitudes & Global",
    fajrAngle = 18.0,
    ishaAngle = 18.0,
  );

  companion object {
    fun fromId(id: String?): CalculationMethod = entries.firstOrNull { it.id == id } ?: MWL

    /** Suggests a regionally appropriate default calculation method based on GPS coordinates. */
    fun recommendedForCoordinates(latitude: Double, longitude: Double): CalculationMethod {
      return when {
        // North America
        latitude in 15.0..72.0 && longitude in -168.0..-52.0 -> ISNA
        // Arabian Peninsula
        latitude in 12.0..32.5 && longitude in 34.0..60.0 -> MAKKAH
        // Egypt & North/East Africa
        latitude in 20.0..33.0 && longitude in 24.0..35.0 -> EGYPT
        // Turkey
        latitude in 35.8..42.2 && longitude in 25.8..44.8 -> DIYANET
        // South Asia (Pakistan, India, Bangladesh)
        latitude in 5.0..37.5 && longitude in 60.5..97.5 -> KARACHI
        // Southeast Asia
        latitude in -11.0..10.0 && longitude in 94.0..141.0 -> JAKIM
        // Iran
        latitude in 25.0..40.0 && longitude in 44.0..63.5 -> TEHRAN
        // High latitudes (UK, Scandinavia, northern Europe)
        kotlin.math.abs(latitude) >= 48.0 -> MOONSIGHTING
        else -> MWL
      }
    }
  }
}

enum class AsrJuristicMethod(
  val id: String,
  val displayName: String,
  val description: String,
  val shadowFactor: Double,
) {
  STANDARD(
    id = "STANDARD",
    displayName = "Standard (Shafi'i, Maliki, Hanbali)",
    description = "Shadow length equals object height + noon shadow",
    shadowFactor = 1.0,
  ),
  HANAFI(
    id = "HANAFI",
    displayName = "Hanafi",
    description = "Shadow length equals twice object height + noon shadow",
    shadowFactor = 2.0,
  );

  companion object {
    fun fromId(id: String?): AsrJuristicMethod = entries.firstOrNull { it.id == id } ?: STANDARD
  }
}

enum class HighLatitudeRule(
  val id: String,
  val displayName: String,
  val description: String,
) {
  ANGLE_BASED(
    id = "ANGLE_BASED",
    displayName = "Angle-Based (Recommended)",
    description = "Uses angle/60 of night duration when twilight is continuous",
  ),
  MIDDLE_OF_NIGHT(
    id = "MIDDLE_OF_NIGHT",
    displayName = "Middle of the Night",
    description = "Fajr and Isha never pass the midpoint between Sunset and Sunrise",
  ),
  ONE_SEVENTH(
    id = "ONE_SEVENTH",
    displayName = "One-Seventh of the Night",
    description = "Uses 1/7 of the night before Sunrise and after Sunset",
  ),
  NONE(
    id = "NONE",
    displayName = "Astronomical Only (No Fallback)",
    description = "Leaves Fajr or Isha blank if the sun does not reach the angle",
  );

  companion object {
    fun fromId(id: String?): HighLatitudeRule = entries.firstOrNull { it.id == id } ?: ANGLE_BASED
  }
}

enum class PrayerName(val label: String, val arabicLabel: String, val isFard: Boolean) {
  FAJR("Fajr", "الفجر", true),
  SUNRISE("Sunrise", "الشروق", false),
  DHUHR("Dhuhr", "الظهر", true),
  ASR("Asr", "العصر", true),
  MAGHRIB("Maghrib", "المغرب", true),
  ISHA("Isha", "العشاء", true),
}

data class HijriDate(
  val year: Int,
  val month: Int,
  val day: Int,
  val monthName: String,
)

data class DailyPrayerTimes(
  val year: Int,
  val month: Int, // 1-12
  val dayOfMonth: Int,
  val dayOfWeekShort: String,
  val dayOfWeekFull: String,
  val hijriDate: HijriDate,
  val fajrMinutes: Int?,
  val sunriseMinutes: Int?,
  val dhuhrMinutes: Int?,
  val asrMinutes: Int?,
  val maghribMinutes: Int?,
  val ishaMinutes: Int?,
  val midnightMinutes: Int?,
  val lastThirdNightMinutes: Int?,
  val timezoneOffsetHours: Double,
  val isToday: Boolean,
  val isFriday: Boolean,
) {
  fun timeFor(prayer: PrayerName): Int? =
    when (prayer) {
      PrayerName.FAJR -> fajrMinutes
      PrayerName.SUNRISE -> sunriseMinutes
      PrayerName.DHUHR -> dhuhrMinutes
      PrayerName.ASR -> asrMinutes
      PrayerName.MAGHRIB -> maghribMinutes
      PrayerName.ISHA -> ishaMinutes
    }
}

enum class LocationSource {
  GPS,
  MANUAL,
  NONE,
}

data class UserLocation(
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val placeName: String = "",
  val timezoneId: String = java.util.TimeZone.getDefault().id,
  val source: LocationSource = LocationSource.NONE,
  val accuracyMeters: Float? = null,
  val updatedAtMillis: Long? = null,
) {
  val hasCoordinates: Boolean
    get() = source != LocationSource.NONE
}

data class PrayerSettings(
  val method: CalculationMethod = CalculationMethod.MWL,
  val asrMethod: AsrJuristicMethod = AsrJuristicMethod.STANDARD,
  val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
  val use24HourFormat: Boolean = false,
  val dhuhrOffsetMinutes: Int = 1,
  val autoMethodFromGps: Boolean = true,
)

data class QiblaInfo(
  val bearingDegrees: Double,
  val cardinalDirection: String,
  val distanceKm: Double,
)

data class NextPrayerInfo(
  val prayer: PrayerName,
  val targetMinutesTodayOrTomorrow: Int,
  val isTomorrow: Boolean,
  val remainingSeconds: Long,
  val progressFraction: Float,
)
