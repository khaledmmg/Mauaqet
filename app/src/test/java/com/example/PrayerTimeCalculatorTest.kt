package com.example

import com.example.data.pdf.MonthlyPrayerPdfGenerator
import com.example.domain.calculator.HijriCalendar
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.OfflineCityGazetteer
import com.example.domain.model.PrayerSettings
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimeCalculatorTest {

  @Test
  fun makkahDailyTimesAreChronologicallyOrderedAndAccurate() {
    val tz = TimeZone.getTimeZone("Asia/Riyadh")
    val settings = PrayerSettings(method = CalculationMethod.MAKKAH)
    val times =
      PrayerTimeCalculator.computeDailyTimes(
        year = 2026,
        month = 3,
        day = 21, // Spring equinox
        latitude = 21.4225,
        longitude = 39.8262,
        timeZone = tz,
        settings = settings,
      )

    val fajr = times.fajrMinutes!!
    val sunrise = times.sunriseMinutes!!
    val dhuhr = times.dhuhrMinutes!!
    val asr = times.asrMinutes!!
    val maghrib = times.maghribMinutes!!
    val isha = times.ishaMinutes!!

    assertTrue(fajr < sunrise)
    assertTrue(sunrise < dhuhr)
    assertTrue(dhuhr < asr)
    assertTrue(asr < maghrib)
    assertTrue(maghrib < isha)

    // Umm Al-Qura Isha is strictly 90 minutes after Maghrib
    assertEquals(90, isha - maghrib)
    // Equinox Dhuhr in Makkah (39.826E, UTC+3) should be around 12:28 PM (~748 min)
    assertTrue("Dhuhr was $dhuhr", dhuhr in 735..760)
  }

  @Test
  fun hanafiAsrIsLaterThanStandardAsr() {
    val tz = TimeZone.getTimeZone("Africa/Cairo")
    val standard =
      PrayerTimeCalculator.computeDailyTimes(
        year = 2026,
        month = 6,
        day = 15,
        latitude = 30.0444,
        longitude = 31.2357,
        timeZone = tz,
        settings = PrayerSettings(asrMethod = AsrJuristicMethod.STANDARD),
      )
    val hanafi =
      PrayerTimeCalculator.computeDailyTimes(
        year = 2026,
        month = 6,
        day = 15,
        latitude = 30.0444,
        longitude = 31.2357,
        timeZone = tz,
        settings = PrayerSettings(asrMethod = AsrJuristicMethod.HANAFI),
      )

    assertTrue(hanafi.asrMinutes!! > standard.asrMinutes!! + 20)
  }

  @Test
  fun highLatitudeSummerGeneratesValidFajrAndIshaWithAngleBasedRule() {
    val tz = TimeZone.getTimeZone("Europe/London")
    val juneLondon =
      PrayerTimeCalculator.computeMonthlyTimes(
        year = 2026,
        month = 6,
        latitude = 51.5074,
        longitude = -0.1278,
        timeZone = tz,
        settings =
          PrayerSettings(
            method = CalculationMethod.MWL,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
          ),
      )

    assertEquals(30, juneLondon.size)
    juneLondon.forEach { day ->
      assertNotNull(day.fajrMinutes)
      assertNotNull(day.sunriseMinutes)
      assertNotNull(day.dhuhrMinutes)
      assertNotNull(day.asrMinutes)
      assertNotNull(day.maghribMinutes)
      assertNotNull(day.ishaMinutes)
      assertTrue(day.fajrMinutes!! < day.sunriseMinutes!!)
    }
  }

  @Test
  fun monthlyLeapYearFebruaryHas29DaysAndNonLeapHas28() {
    val tz = TimeZone.getTimeZone("Asia/Tokyo")
    val feb2024 =
      PrayerTimeCalculator.computeMonthlyTimes(
        year = 2024,
        month = 2,
        latitude = 35.6762,
        longitude = 139.6503,
        timeZone = tz,
        settings = PrayerSettings(),
      )
    val feb2026 =
      PrayerTimeCalculator.computeMonthlyTimes(
        year = 2026,
        month = 2,
        latitude = 35.6762,
        longitude = 139.6503,
        timeZone = tz,
        settings = PrayerSettings(),
      )

    assertEquals(29, feb2024.size)
    assertEquals(28, feb2026.size)
  }

  @Test
  fun qiblaBearingFromNewYorkPointsNortheast() {
    val qibla = PrayerTimeCalculator.computeQibla(40.7128, -74.0060)
    assertTrue("Expected ~58 deg NE, got ${qibla.bearingDegrees}", qibla.bearingDegrees in 55.0..62.0)
    assertEquals("NE", qibla.cardinalDirection)
  }

  @Test
  fun hijriConversionReturnsValidRange() {
    val hijri = HijriCalendar.fromGregorian(2026, 12, 6)
    assertTrue(hijri.year in 1447..1449)
    assertTrue(hijri.month in 1..12)
    assertTrue(hijri.day in 1..30)
  }

  @Test
  fun offlineGazetteerResolvesNearestCityAndSearch() {
    val exactCairo = OfflineCityGazetteer.findNearestCityLabel(30.05, 31.24)
    assertEquals("Cairo, Egypt", exactCairo)

    val nearLondon = OfflineCityGazetteer.findNearestCityLabel(51.85, -0.35)
    assertEquals("Near London, United Kingdom", nearLondon)

    val searchResults = OfflineCityGazetteer.search("kuala")
    assertTrue(searchResults.any { it.name == "Kuala Lumpur" && it.timezoneId == "Asia/Kuala_Lumpur" })
  }

  @Test
  fun pdfFileNameIsSanitized() {
    val fileName = MonthlyPrayerPdfGenerator.buildDefaultFileName("December 2026", "Cairo, Egypt")
    assertEquals("Mawaqit_Cairo_December_2026.pdf", fileName)
  }
}
