package com.example.data.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerSettings
import com.example.domain.model.QiblaInfo
import com.example.domain.model.UserLocation
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders a printable A4 Portrait PDF timetable of monthly prayer times completely offline using
 * Android's native [PdfDocument] API.
 */
object MonthlyPrayerPdfGenerator {

  private const val PAGE_WIDTH = 595 // A4 width in points (72 DPI)
  private const val PAGE_HEIGHT = 842 // A4 height in points (72 DPI)
  private const val MARGIN_X = 32f

  private const val EMERALD_DARK = 0xFF072823.toInt()
  private const val EMERALD_ACCENT = 0xFF0D4F47.toInt()
  private const val GOLD_ACCENT = 0xFFB68129.toInt()
  private const val GOLD_LIGHT = 0xFFE6B85C.toInt()
  private const val IVORY_TEXT = 0xFFF6F1E7.toInt()
  private const val INK_TEXT = 0xFF151E1C.toInt()
  private const val MUTED_TEXT = 0xFF586661.toInt()
  private const val ROW_ALT_BG = 0xFFF5F0E7.toInt()
  private const val FRIDAY_ROW_BG = 0xFFFCF3DE.toInt()
  private const val TODAY_ROW_BG = 0xFFCDEBE4.toInt()
  private const val GRID_LINE = 0xFFDCD6CA.toInt()

  fun buildDefaultFileName(monthLabel: String, placeName: String): String {
    val cleanMonth = monthLabel.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
    val cleanPlace =
      placeName.substringBefore(",").replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(24)
    return if (cleanPlace.isNotBlank()) {
      "Mawaqit_${cleanPlace}_${cleanMonth}.pdf"
    } else {
      "Mawaqit_${cleanMonth}.pdf"
    }
  }

  fun writePdfToStream(
    outputStream: OutputStream,
    monthLabel: String,
    hijriSpanLabel: String,
    location: UserLocation,
    settings: PrayerSettings,
    qiblaInfo: QiblaInfo?,
    monthlyTimes: List<DailyPrayerTimes>,
  ) {
    val document = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
    val page = document.startPage(pageInfo)
    val canvas = page.canvas

    // 1. Header Banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD_DARK }
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, headerPaint)

    val goldBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_LIGHT }
    canvas.drawRect(0f, 114f, PAGE_WIDTH.toFloat(), 118f, goldBarPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = IVORY_TEXT
        textSize = 20f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      }
    canvas.drawText("Mawaqit — Monthly Prayer Timetable", MARGIN_X, 36f, titlePaint)

    val subtitlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = GOLD_LIGHT
        textSize = 12.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val monthHeader =
      if (hijriSpanLabel.isNotBlank()) "$monthLabel   •   $hijriSpanLabel" else monthLabel
    canvas.drawText(monthHeader, MARGIN_X, 57f, subtitlePaint)

    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(205, 224, 219)
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val coords = PrayerTimeCalculator.formatCoordinates(location.latitude, location.longitude)
    val qiblaPart =
      if (qiblaInfo != null) {
        "  •  Qibla ${qiblaInfo.bearingDegrees.roundToInt()}° ${qiblaInfo.cardinalDirection}"
      } else ""
    canvas.drawText(
      "Location: ${location.placeName.ifBlank { coords }} ($coords)  •  TZ: ${location.timezoneId}$qiblaPart",
      MARGIN_X,
      78f,
      metaPaint,
    )

    val asrLabel = if (settings.asrMethod.shadowFactor > 1.5) "Hanafi" else "Standard"
    canvas.drawText(
      "Method: ${settings.method.displayName}  •  Asr: $asrLabel  •  High Latitude: ${settings.highLatitudeRule.displayName}",
      MARGIN_X,
      95f,
      metaPaint,
    )

    // 2. Table Column Geometry
    val tableTop = 136f
    val tableWidth = PAGE_WIDTH - MARGIN_X * 2f // 531pt
    // Column widths sum = 531
    val colWidths = floatArrayOf(46f, 76f, 68f, 68f, 68f, 68f, 68f, 69f)
    val colHeaders = listOf("Day", "Hijri", "Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    // Header Row
    val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EMERALD_ACCENT }
    canvas.drawRect(MARGIN_X, tableTop, MARGIN_X + tableWidth, tableTop + 24f, tableHeaderBg)

    val headerTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

    var cursorX = MARGIN_X
    colHeaders.forEachIndexed { idx, label ->
      headerTextPaint.textAlign = if (idx <= 1) Paint.Align.LEFT else Paint.Align.CENTER
      val tx = if (idx <= 1) cursorX + 6f else cursorX + colWidths[idx] / 2f
      canvas.drawText(label, tx, tableTop + 16f, headerTextPaint)
      cursorX += colWidths[idx]
    }

    // 3. Daily Rows (31 rows max -> 20.5pt height fits nicely up to ~795pt)
    val rowHeight = 20.8f
    val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = GRID_LINE
      strokeWidth = 0.6f
    }
    val cellPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_TEXT
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
    val cellBoldPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK_TEXT
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val mutedCellPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MUTED_TEXT
        textSize = 8.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }

    var rowTop = tableTop + 24f
    val use24 = settings.use24HourFormat

    monthlyTimes.forEachIndexed { index, day ->
      when {
        day.isToday -> {
          rowBgPaint.color = TODAY_ROW_BG
          canvas.drawRect(MARGIN_X, rowTop, MARGIN_X + tableWidth, rowTop + rowHeight, rowBgPaint)
        }
        day.isFriday -> {
          rowBgPaint.color = FRIDAY_ROW_BG
          canvas.drawRect(MARGIN_X, rowTop, MARGIN_X + tableWidth, rowTop + rowHeight, rowBgPaint)
        }
        index % 2 == 1 -> {
          rowBgPaint.color = ROW_ALT_BG
          canvas.drawRect(MARGIN_X, rowTop, MARGIN_X + tableWidth, rowTop + rowHeight, rowBgPaint)
        }
      }

      canvas.drawLine(MARGIN_X, rowTop + rowHeight, MARGIN_X + tableWidth, rowTop + rowHeight, linePaint)

      val dayText = String.format(Locale.US, "%02d %s", day.dayOfMonth, day.dayOfWeekShort)
      val hijriText = "${day.hijriDate.day} ${day.hijriDate.monthName.take(6)}"
      val values =
        listOf(
          dayText,
          hijriText,
          PrayerTimeCalculator.formatMinutes(day.fajrMinutes, use24),
          PrayerTimeCalculator.formatMinutes(day.sunriseMinutes, use24),
          PrayerTimeCalculator.formatMinutes(day.dhuhrMinutes, use24),
          PrayerTimeCalculator.formatMinutes(day.asrMinutes, use24),
          PrayerTimeCalculator.formatMinutes(day.maghribMinutes, use24),
          PrayerTimeCalculator.formatMinutes(day.ishaMinutes, use24),
        )

      var x = MARGIN_X
      values.forEachIndexed { colIdx, text ->
        val p =
          when {
            colIdx == 0 && (day.isToday || day.isFriday) -> cellBoldPaint.apply {
              color = if (day.isFriday && !day.isToday) GOLD_ACCENT else INK_TEXT
            }
            colIdx == 1 || colIdx == 3 -> mutedCellPaint
            day.isToday -> cellBoldPaint.apply { color = EMERALD_DARK }
            else -> cellPaint
          }
        p.textAlign = if (colIdx <= 1) Paint.Align.LEFT else Paint.Align.CENTER
        val tx = if (colIdx <= 1) x + 6f else x + colWidths[colIdx] / 2f
        canvas.drawText(text, tx, rowTop + 14.2f, p)
        x += colWidths[colIdx]
      }

      rowTop += rowHeight
    }

    // 4. Footer
    val footerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MUTED_TEXT
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
      }
    canvas.drawText(
      "Generated offline on-device by Mawaqit  •  Astronomical solar calculation for $coords",
      MARGIN_X,
      (PAGE_HEIGHT - 20).toFloat(),
      footerPaint,
    )

    document.finishPage(page)
    document.writeTo(outputStream)
    outputStream.flush()
    document.close()
  }

  /**
   * Saves the PDF directly into the public Downloads directory on Android 10+ (API 29+) without
   * requiring any storage permission. Returns the inserted [Uri] on success, or null on < API 29
   * (which should fall back to Storage Access Framework CreateDocument).
   */
  fun saveDirectlyToDownloadsIfSupported(
    context: Context,
    fileName: String,
    monthLabel: String,
    hijriSpanLabel: String,
    location: UserLocation,
    settings: PrayerSettings,
    qiblaInfo: QiblaInfo?,
    monthlyTimes: List<DailyPrayerTimes>,
  ): Uri? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null

    val resolver = context.contentResolver
    val values =
      ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Mawaqit")
        put(MediaStore.Downloads.IS_PENDING, 1)
      }

    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
    return try {
      resolver.openOutputStream(uri)?.use { out ->
        writePdfToStream(
          outputStream = out,
          monthLabel = monthLabel,
          hijriSpanLabel = hijriSpanLabel,
          location = location,
          settings = settings,
          qiblaInfo = qiblaInfo,
          monthlyTimes = monthlyTimes,
        )
      }
      values.clear()
      values.put(MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      uri
    } catch (e: Exception) {
      resolver.delete(uri, null, null)
      throw e
    }
  }

  /** Writes a temporary shareable PDF into app cache and exposes a FileProvider content URI. */
  fun createShareablePdfUri(
    context: Context,
    fileName: String,
    monthLabel: String,
    hijriSpanLabel: String,
    location: UserLocation,
    settings: PrayerSettings,
    qiblaInfo: QiblaInfo?,
    monthlyTimes: List<DailyPrayerTimes>,
  ): Uri {
    val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val file = File(dir, fileName)
    FileOutputStream(file).use { out ->
      writePdfToStream(
        outputStream = out,
        monthLabel = monthLabel,
        hijriSpanLabel = hijriSpanLabel,
        location = location,
        settings = settings,
        qiblaInfo = qiblaInfo,
        monthlyTimes = monthlyTimes,
      )
    }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }
}
