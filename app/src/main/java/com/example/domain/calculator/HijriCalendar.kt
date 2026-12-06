package com.example.domain.calculator

import com.example.domain.model.HijriDate
import kotlin.math.floor

/**
 * Converts Gregorian calendar dates to the Hijri (Islamic) calendar using tabular astronomical
 * Julian Day Number arithmetic compatible with Android API 24+.
 */
object HijriCalendar {

  private val HIJRI_MONTHS =
    listOf(
      "Muharram",
      "Safar",
      "Rabi' al-Awwal",
      "Rabi' al-Thani",
      "Jumada al-Awwal",
      "Jumada al-Akhirah",
      "Rajab",
      "Sha'ban",
      "Ramadan",
      "Shawwal",
      "Dhu al-Qi'dah",
      "Dhu al-Hijjah",
    )

  fun gregorianToJulianDay(year: Int, month: Int, day: Int): Int {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = y / 100
    val b = 2 - a + (a / 4)
    return floor(365.25 * (y + 4716)).toInt() +
      floor(30.6001 * (m + 1)).toInt() +
      day +
      b -
      1524
  }

  fun fromGregorian(year: Int, month: Int, day: Int): HijriDate {
    val jd = gregorianToJulianDay(year, month, day)
    // Kuwaiti / arithmetic Islamic calendar epoch conversion
    val l = jd - 1948440 + 10632
    val n = floor((l - 1) / 10631.0).toInt()
    val l1 = l - 10631 * n + 354
    val j =
      (floor((10985 - l1) / 5316.0).toInt()) * (floor((50 * l1) / 17719.0).toInt()) +
        (floor(l1 / 5670.0).toInt()) * (floor((43 * l1) / 15238.0).toInt())
    val l2 =
      l1 -
        (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
        (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) +
        29
    val hMonth = floor((24 * l2) / 709.0).toInt().coerceIn(1, 12)
    val hDay = (l2 - floor((709 * hMonth) / 24.0).toInt()).coerceIn(1, 30)
    val hYear = 30 * n + j - 30

    return HijriDate(
      year = hYear,
      month = hMonth,
      day = hDay,
      monthName = HIJRI_MONTHS[hMonth - 1],
    )
  }

  fun formatSpan(first: HijriDate, last: HijriDate): String {
    return if (first.year == last.year && first.month == last.month) {
      "${first.monthName} ${first.year} AH"
    } else if (first.year == last.year) {
      "${first.monthName} – ${last.monthName} ${first.year} AH"
    } else {
      "${first.monthName} ${first.year} – ${last.monthName} ${last.year} AH"
    }
  }
}
