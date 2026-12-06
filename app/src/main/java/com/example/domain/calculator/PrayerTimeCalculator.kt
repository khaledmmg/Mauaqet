package com.example.domain.calculator

import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
import com.example.domain.model.PrayerSettings
import com.example.domain.model.QiblaInfo
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure astronomical Islamic prayer time calculator using Jean Meeus solar ephemeris equations,
 * per-day timezone DST offsets, global high-latitude twilight adjustments, and Great-Circle Qibla
 * bearing calculation.
 */
object PrayerTimeCalculator {

  private const val KAABA_LATITUDE = 21.422487
  private const val KAABA_LONGITUDE = 39.826206
  private const val EARTH_RADIUS_KM = 6371.0
  private const val SUNRISE_SUNSET_ANGLE = 0.833333

  private val SHORT_DAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
  private val FULL_DAYS =
    listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

  fun computeMonthlyTimes(
    year: Int,
    month: Int, // 1..12
    latitude: Double,
    longitude: Double,
    timeZone: TimeZone,
    settings: PrayerSettings,
    todayCalendar: Calendar = Calendar.getInstance(timeZone),
  ): List<DailyPrayerTimes> {
    val cal = GregorianCalendar(timeZone).apply { set(year, month - 1, 1, 12, 0, 0) }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayYear = todayCalendar.get(Calendar.YEAR)
    val todayMonth = todayCalendar.get(Calendar.MONTH) + 1
    val todayDay = todayCalendar.get(Calendar.DAY_OF_MONTH)

    return (1..daysInMonth).map { day ->
      computeDailyTimes(
        year = year,
        month = month,
        day = day,
        latitude = latitude,
        longitude = longitude,
        timeZone = timeZone,
        settings = settings,
        isToday = (year == todayYear && month == todayMonth && day == todayDay),
      )
    }
  }

  fun computeDailyTimes(
    year: Int,
    month: Int, // 1..12
    day: Int,
    latitude: Double,
    longitude: Double,
    timeZone: TimeZone,
    settings: PrayerSettings,
    isToday: Boolean = false,
  ): DailyPrayerTimes {
    val cal =
      GregorianCalendar(timeZone).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val dowIndex = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
    val tzOffsetHours = timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
    val jd = julianDate(year, month, day) - longitude / 360.0
    val method = settings.method

    // Approximate initial fractions of day (in day units)
    var fajrH = sunAltitudeTime(jd, latitude, -method.fajrAngle, 5.0 / 24.0, isMorning = true)
    var sunriseH =
      sunAltitudeTime(jd, latitude, -SUNRISE_SUNSET_ANGLE, 6.0 / 24.0, isMorning = true)
    val dhuhrH = computeMidDay(jd, 12.0 / 24.0)
    val asrH = computeAsrTime(jd, latitude, settings.asrMethod.shadowFactor, 15.0 / 24.0)
    var sunsetH =
      sunAltitudeTime(jd, latitude, -SUNRISE_SUNSET_ANGLE, 18.0 / 24.0, isMorning = false)

    val maghribAngle = method.maghribAngle
    var maghribH =
      if (maghribAngle != null) {
        sunAltitudeTime(jd, latitude, -maghribAngle, 18.0 / 24.0, isMorning = false)
      } else {
        sunsetH
      }

    var ishaH =
      if (method.ishaIntervalMinutes != null) {
        maghribH?.plus(method.ishaIntervalMinutes / 60.0)
      } else {
        sunAltitudeTime(jd, latitude, -method.ishaAngle, 19.5 / 24.0, isMorning = false)
      }

    // Refine with second iteration using previous estimates
    fajrH =
      sunAltitudeTime(jd, latitude, -method.fajrAngle, (fajrH ?: 5.0) / 24.0, isMorning = true)
    sunriseH =
      sunAltitudeTime(
        jd,
        latitude,
        -SUNRISE_SUNSET_ANGLE,
        (sunriseH ?: 6.0) / 24.0,
        isMorning = true,
      )
    val dhuhrRefined = computeMidDay(jd, dhuhrH / 24.0)
    val asrRefined =
      computeAsrTime(jd, latitude, settings.asrMethod.shadowFactor, (asrH ?: 15.0) / 24.0)
    sunsetH =
      sunAltitudeTime(
        jd,
        latitude,
        -SUNRISE_SUNSET_ANGLE,
        (sunsetH ?: 18.0) / 24.0,
        isMorning = false,
      )
    maghribH =
      if (maghribAngle != null) {
        sunAltitudeTime(jd, latitude, -maghribAngle, (maghribH ?: 18.0) / 24.0, isMorning = false)
      } else {
        sunsetH
      }
    ishaH =
      if (method.ishaIntervalMinutes != null) {
        maghribH?.plus(method.ishaIntervalMinutes / 60.0)
      } else {
        sunAltitudeTime(jd, latitude, -method.ishaAngle, (ishaH ?: 19.5) / 24.0, isMorning = false)
      }

    // Convert solar-relative hours to local clock hours
    fun toLocalHours(solarHours: Double?): Double? =
      solarHours?.let { it + tzOffsetHours - longitude / 15.0 }

    var fajrLocal = toLocalHours(fajrH)
    val sunriseLocal = toLocalHours(sunriseH)
    val dhuhrLocal =
      dhuhrRefined + tzOffsetHours - longitude / 15.0 + settings.dhuhrOffsetMinutes / 60.0
    val asrLocal = toLocalHours(asrRefined)
    val sunsetLocal = toLocalHours(sunsetH)
    var maghribLocal = toLocalHours(maghribH)
    var ishaLocal = toLocalHours(ishaH)

    // High-latitude adjustments when sunset and sunrise exist
    if (sunriseLocal != null && sunsetLocal != null && settings.highLatitudeRule != HighLatitudeRule.NONE) {
      val nightDuration = positiveMod(sunriseLocal - sunsetLocal, 24.0)
      val fajrPortion = nightPortion(method.fajrAngle, nightDuration, settings.highLatitudeRule)
      if (fajrLocal == null || positiveMod(sunriseLocal - fajrLocal, 24.0) > fajrPortion) {
        fajrLocal = sunriseLocal - fajrPortion
      }

      if (method.ishaIntervalMinutes == null) {
        val ishaPortion = nightPortion(method.ishaAngle, nightDuration, settings.highLatitudeRule)
        if (ishaLocal == null || positiveMod(ishaLocal - sunsetLocal, 24.0) > ishaPortion) {
          ishaLocal = sunsetLocal + ishaPortion
        }
      } else if (maghribLocal != null) {
        ishaLocal = maghribLocal + method.ishaIntervalMinutes / 60.0
      }

      if (maghribAngle != null) {
        val maghribPortion = nightPortion(maghribAngle, nightDuration, settings.highLatitudeRule)
        if (maghribLocal == null || positiveMod(maghribLocal - sunsetLocal, 24.0) > maghribPortion) {
          maghribLocal = sunsetLocal + maghribPortion
        }
      }
    }

    // Islamic midnight (midpoint from sunset/maghrib to next fajr/sunrise) & last third of night
    val nightStart = sunsetLocal ?: maghribLocal
    val nightEnd = sunriseLocal
    var midnightMin: Int? = null
    var lastThirdMin: Int? = null
    if (nightStart != null && nightEnd != null) {
      val nightLen = positiveMod(nightEnd - nightStart, 24.0)
      midnightMin = hoursToWrappedMinutes(nightStart + nightLen / 2.0)
      lastThirdMin = hoursToWrappedMinutes(nightStart + nightLen * (2.0 / 3.0))
    }

    return DailyPrayerTimes(
      year = year,
      month = month,
      dayOfMonth = day,
      dayOfWeekShort = SHORT_DAYS[dowIndex],
      dayOfWeekFull = FULL_DAYS[dowIndex],
      hijriDate = HijriCalendar.fromGregorian(year, month, day),
      fajrMinutes = fajrLocal?.let(::hoursToWrappedMinutes),
      sunriseMinutes = sunriseLocal?.let(::hoursToWrappedMinutes),
      dhuhrMinutes = hoursToWrappedMinutes(dhuhrLocal),
      asrMinutes = asrLocal?.let(::hoursToWrappedMinutes),
      maghribMinutes = maghribLocal?.let(::hoursToWrappedMinutes),
      ishaMinutes = ishaLocal?.let(::hoursToWrappedMinutes),
      midnightMinutes = midnightMin,
      lastThirdNightMinutes = lastThirdMin,
      timezoneOffsetHours = tzOffsetHours,
      isToday = isToday,
      isFriday = dowIndex == Calendar.FRIDAY - 1,
    )
  }

  private fun nightPortion(angle: Double, nightDuration: Double, rule: HighLatitudeRule): Double {
    return when (rule) {
      HighLatitudeRule.ANGLE_BASED -> (angle / 60.0) * nightDuration
      HighLatitudeRule.MIDDLE_OF_NIGHT -> nightDuration / 2.0
      HighLatitudeRule.ONE_SEVENTH -> nightDuration / 7.0
      HighLatitudeRule.NONE -> nightDuration
    }
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private data class SunPosition(val declinationDeg: Double, val equationOfTimeHours: Double)

  private fun sunPosition(jd: Double): SunPosition {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val raHours = fixHour(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
    val declDeg = asinDeg(sinDeg(e) * sinDeg(l))
    var eqt = q / 15.0 - raHours
    if (eqt > 12.0) eqt -= 24.0
    if (eqt < -12.0) eqt += 24.0
    return SunPosition(declDeg, eqt)
  }

  private fun computeMidDay(jd: Double, dayFraction: Double): Double {
    val pos = sunPosition(jd + dayFraction)
    return fixHour(12.0 - pos.equationOfTimeHours)
  }

  private fun sunAltitudeTime(
    jd: Double,
    latitude: Double,
    altitudeDeg: Double,
    dayFraction: Double,
    isMorning: Boolean,
  ): Double? {
    val pos = sunPosition(jd + dayFraction)
    val noon = fixHour(12.0 - pos.equationOfTimeHours)
    val denom = cosDeg(latitude) * cosDeg(pos.declinationDeg)
    if (abs(denom) < 1e-10) return null
    val cosH = (sinDeg(altitudeDeg) - sinDeg(latitude) * sinDeg(pos.declinationDeg)) / denom
    if (cosH < -1.0 || cosH > 1.0) return null
    val hourAngle = acosDeg(cosH) / 15.0
    return if (isMorning) noon - hourAngle else noon + hourAngle
  }

  private fun computeAsrTime(
    jd: Double,
    latitude: Double,
    shadowFactor: Double,
    dayFraction: Double,
  ): Double? {
    val pos = sunPosition(jd + dayFraction)
    val altitudeDeg = atanDeg(1.0 / (shadowFactor + tanDeg(abs(latitude - pos.declinationDeg))))
    return sunAltitudeTime(jd, latitude, altitudeDeg, dayFraction, isMorning = false)
  }

  fun computeQibla(latitude: Double, longitude: Double): QiblaInfo {
    val lat1 = Math.toRadians(latitude)
    val lon1 = Math.toRadians(longitude)
    val lat2 = Math.toRadians(KAABA_LATITUDE)
    val lon2 = Math.toRadians(KAABA_LONGITUDE)
    val dLon = lon2 - lon1

    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    val bearing = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0

    // Haversine distance
    val dLat = lat2 - lat1
    val a = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    val distanceKm = EARTH_RADIUS_KM * c

    val cardinals = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val cardinal = cardinals[((bearing + 22.5) / 45.0).toInt() % 8]
    return QiblaInfo(bearingDegrees = bearing, cardinalDirection = cardinal, distanceKm = distanceKm)
  }

  fun findNextPrayer(
    today: DailyPrayerTimes,
    tomorrow: DailyPrayerTimes,
    nowHour: Int,
    nowMinute: Int,
    nowSecond: Int,
  ): NextPrayerInfo? {
    val nowSeconds = nowHour * 3600L + nowMinute * 60L + nowSecond
    val prayers = PrayerName.entries

    val validToday = prayers.mapNotNull { name -> today.timeFor(name)?.let { name to it } }
    if (validToday.isEmpty()) return null

    val nextIndex = validToday.indexOfFirst { (_, min) -> min * 60L > nowSeconds }
    if (nextIndex >= 0) {
      val (nextPrayer, nextMin) = validToday[nextIndex]
      val prevMin = if (nextIndex > 0) validToday[nextIndex - 1].second else (today.ishaMinutes ?: 0) - 1440
      val nextSec = nextMin * 60L
      val prevSec = prevMin * 60L
      val span = (nextSec - prevSec).coerceAtLeast(1L)
      val elapsed = (nowSeconds - prevSec).coerceIn(0L, span)
      return NextPrayerInfo(
        prayer = nextPrayer,
        targetMinutesTodayOrTomorrow = nextMin,
        isTomorrow = false,
        remainingSeconds = nextSec - nowSeconds,
        progressFraction = elapsed.toFloat() / span.toFloat(),
      )
    }

    // After Isha -> next is tomorrow's Fajr
    val tomorrowFajr = tomorrow.fajrMinutes ?: return null
    val todayLast = validToday.last().second
    val targetSec = (1440L + tomorrowFajr) * 60L
    val prevSec = todayLast * 60L
    val span = (targetSec - prevSec).coerceAtLeast(1L)
    val elapsed = (nowSeconds - prevSec).coerceIn(0L, span)
    return NextPrayerInfo(
      prayer = PrayerName.FAJR,
      targetMinutesTodayOrTomorrow = tomorrowFajr,
      isTomorrow = true,
      remainingSeconds = targetSec - nowSeconds,
      progressFraction = elapsed.toFloat() / span.toFloat(),
    )
  }

  fun formatMinutes(minutes: Int?, use24Hour: Boolean): String {
    if (minutes == null) return "--:--"
    val wrapped = ((minutes % 1440) + 1440) % 1440
    val hour24 = wrapped / 60
    val min = wrapped % 60
    return if (use24Hour) {
      String.format(Locale.US, "%02d:%02d", hour24, min)
    } else {
      val amPm = if (hour24 < 12) "AM" else "PM"
      val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
      String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }
  }

  fun formatMinutesCompact(minutes: Int?, use24Hour: Boolean): String {
    if (minutes == null) return "--:--"
    val wrapped = ((minutes % 1440) + 1440) % 1440
    val hour24 = wrapped / 60
    val min = wrapped % 60
    return if (use24Hour) {
      String.format(Locale.US, "%02d:%02d", hour24, min)
    } else {
      val suffix = if (hour24 < 12) "a" else "p"
      val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
      }
      String.format(Locale.US, "%d:%02d%s", hour12, min, suffix)
    }
  }

  fun formatCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
  }

  fun formatCoordinates(latitude: Double, longitude: Double): String {
    val latDir = if (latitude >= 0) "N" else "S"
    val lonDir = if (longitude >= 0) "E" else "W"
    return String.format(
      Locale.US,
      "%.4f° %s, %.4f° %s",
      abs(latitude),
      latDir,
      abs(longitude),
      lonDir,
    )
  }

  private fun hoursToWrappedMinutes(hours: Double): Int {
    val totalMinutes = (hours * 60.0).roundToInt()
    return ((totalMinutes % 1440) + 1440) % 1440
  }

  private fun positiveMod(a: Double, b: Double): Double {
    val m = a % b
    return if (m < 0) m + b else m
  }

  private fun fixAngle(deg: Double): Double = positiveMod(deg, 360.0)

  private fun fixHour(hours: Double): Double = positiveMod(hours, 24.0)

  private fun sinDeg(deg: Double): Double = sin(deg * PI / 180.0)

  private fun cosDeg(deg: Double): Double = cos(deg * PI / 180.0)

  private fun tanDeg(deg: Double): Double = tan(deg * PI / 180.0)

  private fun asinDeg(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI

  private fun acosDeg(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI

  private fun atanDeg(x: Double): Double = atan(x) * 180.0 / PI

  private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
}
