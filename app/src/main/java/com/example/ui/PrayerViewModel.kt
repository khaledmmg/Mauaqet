package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.CompassSensorManager
import com.example.data.location.CompassState
import com.example.data.location.GpsLocationClient
import com.example.data.location.GpsResult
import com.example.data.pdf.MonthlyPrayerPdfGenerator
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.calculator.HijriCalendar
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.LocationSource
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerSettings
import com.example.domain.model.QiblaInfo
import com.example.domain.model.UserLocation
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GpsBannerIssue {
  NONE,
  PERMISSION_REQUIRED,
  LOCATION_SERVICES_OFF,
  FIX_ERROR,
}

data class YearMonthKey(val year: Int, val month: Int) {
  fun plusMonths(delta: Int): YearMonthKey {
    val totalMonths = year * 12 + (month - 1) + delta
    val newYear = Math.floorDiv(totalMonths, 12)
    val newMonth = Math.floorMod(totalMonths, 12) + 1
    return YearMonthKey(newYear, newMonth)
  }

  fun formattedLabel(): String {
    val monthName = DateFormatSymbols(Locale.getDefault()).months[month - 1]
    return "$monthName $year"
  }
}

data class PrayerUiState(
  val location: UserLocation = UserLocation(),
  val settings: PrayerSettings = PrayerSettings(),
  val selectedMonth: YearMonthKey = currentYearMonth(),
  val monthlyTimes: List<DailyPrayerTimes> = emptyList(),
  val hijriSpanLabel: String = "",
  val todayTimes: DailyPrayerTimes? = null,
  val nextPrayer: NextPrayerInfo? = null,
  val qiblaInfo: QiblaInfo? = null,
  val hasLocationPermission: Boolean = false,
  val isRefreshingGps: Boolean = false,
  val gpsIssue: GpsBannerIssue = GpsBannerIssue.NONE,
  val gpsErrorMessage: String? = null,
  val selectedDayDetail: DailyPrayerTimes? = null,
  val showCoordinateDialog: Boolean = false,
  val isExportingPdf: Boolean = false,
) {
  companion object {
    fun currentYearMonth(): YearMonthKey {
      val cal = Calendar.getInstance()
      return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }
  }
}

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = UserPreferencesRepository(application)
  private val gpsClient = GpsLocationClient(application)
  private val compassManager = CompassSensorManager(application)

  private val selectedMonthFlow = MutableStateFlow(PrayerUiState.currentYearMonth())
  private val isRefreshingGpsFlow = MutableStateFlow(false)
  private val hasPermissionFlow = MutableStateFlow(gpsClient.hasLocationPermission())
  private val gpsIssueFlow =
    MutableStateFlow(
      if (gpsClient.hasLocationPermission()) GpsBannerIssue.NONE
      else GpsBannerIssue.PERMISSION_REQUIRED
    )
  private val gpsErrorMsgFlow = MutableStateFlow<String?>(null)
  private val selectedDayDetailFlow = MutableStateFlow<DailyPrayerTimes?>(null)
  private val showCoordinateDialogFlow = MutableStateFlow(false)
  private val isExportingPdfFlow = MutableStateFlow(false)

  private val tickerFlow = flow {
    while (true) {
      emit(System.currentTimeMillis())
      delay(1_000L)
    }
  }

  val compassState: StateFlow<CompassState> =
    compassManager
      .observeAzimuth()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CompassState())

  private data class CoreInputs(
    val location: UserLocation,
    val settings: PrayerSettings,
    val selectedMonth: YearMonthKey,
    val nowMillis: Long,
  )

  private data class GpsMeta(
    val hasPerm: Boolean,
    val isRefreshing: Boolean,
    val issue: GpsBannerIssue,
    val errorMsg: String?,
  )

  private val coreInputsFlow =
    combine(prefsRepo.locationFlow, prefsRepo.settingsFlow, selectedMonthFlow, tickerFlow) {
      loc,
      settings,
      month,
      now ->
      CoreInputs(loc, settings, month, now)
    }

  private val gpsMetaFlow =
    combine(hasPermissionFlow, isRefreshingGpsFlow, gpsIssueFlow, gpsErrorMsgFlow) {
      hasPerm,
      refreshing,
      issue,
      err ->
      GpsMeta(hasPerm, refreshing, issue, err)
    }

  val uiState: StateFlow<PrayerUiState> =
    combine(
        coreInputsFlow,
        gpsMetaFlow,
        selectedDayDetailFlow,
        showCoordinateDialogFlow,
        isExportingPdfFlow,
      ) { core, gps, dayDetail, showCoordDialog, exportingPdf ->
        val loc = core.location
        val settings = core.settings
        val tz = TimeZone.getTimeZone(loc.timezoneId)
        val nowCal = Calendar.getInstance(tz).apply { timeInMillis = core.nowMillis }

        val monthly =
          if (loc.hasCoordinates) {
            PrayerTimeCalculator.computeMonthlyTimes(
              year = core.selectedMonth.year,
              month = core.selectedMonth.month,
              latitude = loc.latitude,
              longitude = loc.longitude,
              timeZone = tz,
              settings = settings,
              todayCalendar = nowCal,
            )
          } else {
            emptyList()
          }

        val hijriSpan =
          if (monthly.isNotEmpty()) {
            HijriCalendar.formatSpan(monthly.first().hijriDate, monthly.last().hijriDate)
          } else {
            ""
          }

        val todayTimes =
          if (loc.hasCoordinates) {
            PrayerTimeCalculator.computeDailyTimes(
              year = nowCal.get(Calendar.YEAR),
              month = nowCal.get(Calendar.MONTH) + 1,
              day = nowCal.get(Calendar.DAY_OF_MONTH),
              latitude = loc.latitude,
              longitude = loc.longitude,
              timeZone = tz,
              settings = settings,
              isToday = true,
            )
          } else {
            null
          }

        val tomorrowCal =
          (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowTimes =
          if (loc.hasCoordinates) {
            PrayerTimeCalculator.computeDailyTimes(
              year = tomorrowCal.get(Calendar.YEAR),
              month = tomorrowCal.get(Calendar.MONTH) + 1,
              day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
              latitude = loc.latitude,
              longitude = loc.longitude,
              timeZone = tz,
              settings = settings,
              isToday = false,
            )
          } else {
            null
          }

        val nextPrayer =
          if (todayTimes != null && tomorrowTimes != null) {
            PrayerTimeCalculator.findNextPrayer(
              today = todayTimes,
              tomorrow = tomorrowTimes,
              nowHour = nowCal.get(Calendar.HOUR_OF_DAY),
              nowMinute = nowCal.get(Calendar.MINUTE),
              nowSecond = nowCal.get(Calendar.SECOND),
            )
          } else {
            null
          }

        val qibla =
          if (loc.hasCoordinates) {
            PrayerTimeCalculator.computeQibla(loc.latitude, loc.longitude)
          } else {
            null
          }

        PrayerUiState(
          location = loc,
          settings = settings,
          selectedMonth = core.selectedMonth,
          monthlyTimes = monthly,
          hijriSpanLabel = hijriSpan,
          todayTimes = todayTimes,
          nextPrayer = nextPrayer,
          qiblaInfo = qibla,
          hasLocationPermission = gps.hasPerm,
          isRefreshingGps = gps.isRefreshing,
          gpsIssue = gps.issue,
          gpsErrorMessage = gps.errorMsg,
          selectedDayDetail = dayDetail,
          showCoordinateDialog = showCoordDialog,
          isExportingPdf = exportingPdf,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), PrayerUiState())

  init {
    if (gpsClient.hasLocationPermission()) {
      refreshGpsLocation()
    }
  }

  fun onPermissionResult(granted: Boolean) {
    hasPermissionFlow.value = granted || gpsClient.hasLocationPermission()
    if (hasPermissionFlow.value) {
      gpsIssueFlow.value = GpsBannerIssue.NONE
      gpsErrorMsgFlow.value = null
      refreshGpsLocation()
    } else {
      gpsIssueFlow.value = GpsBannerIssue.PERMISSION_REQUIRED
    }
  }

  fun refreshGpsLocation() {
    if (isRefreshingGpsFlow.value) return
    viewModelScope.launch {
      isRefreshingGpsFlow.value = true
      gpsErrorMsgFlow.value = null
      val hasPerm = gpsClient.hasLocationPermission()
      hasPermissionFlow.value = hasPerm
      when (val result = gpsClient.fetchCurrentGpsLocation()) {
        is GpsResult.Success -> {
          prefsRepo.saveLocation(result.location)
          val currentSettings = uiState.value.settings
          if (currentSettings.autoMethodFromGps) {
            val recommended =
              CalculationMethod.recommendedForCoordinates(
                result.location.latitude,
                result.location.longitude,
              )
            prefsRepo.updateCalculationMethod(recommended, disableAuto = false)
          }
          gpsIssueFlow.value = GpsBannerIssue.NONE
        }
        GpsResult.PermissionDenied -> {
          gpsIssueFlow.value = GpsBannerIssue.PERMISSION_REQUIRED
        }
        GpsResult.LocationServicesDisabled -> {
          gpsIssueFlow.value = GpsBannerIssue.LOCATION_SERVICES_OFF
        }
        is GpsResult.Error -> {
          gpsIssueFlow.value = GpsBannerIssue.FIX_ERROR
          gpsErrorMsgFlow.value = result.message
        }
      }
      isRefreshingGpsFlow.value = false
    }
  }

  fun applyManualCoordinates(
    latitude: Double,
    longitude: Double,
    label: String,
    timezoneId: String,
  ) {
    viewModelScope.launch {
      val resolvedLabel =
        label.trim().ifEmpty {
          gpsClient.resolvePlaceNameOfflineFirst(latitude, longitude)
            ?: PrayerTimeCalculator.formatCoordinates(latitude, longitude)
        }
      val newLocation =
        UserLocation(
          latitude = latitude.coerceIn(-90.0, 90.0),
          longitude = longitude.coerceIn(-180.0, 180.0),
          placeName = resolvedLabel,
          timezoneId = timezoneId,
          source = LocationSource.MANUAL,
          accuracyMeters = null,
          updatedAtMillis = System.currentTimeMillis(),
        )
      prefsRepo.saveLocation(newLocation)
      if (uiState.value.settings.autoMethodFromGps) {
        val recommended = CalculationMethod.recommendedForCoordinates(latitude, longitude)
        prefsRepo.updateCalculationMethod(recommended, disableAuto = false)
      }
      gpsIssueFlow.value = GpsBannerIssue.NONE
      gpsErrorMsgFlow.value = null
      showCoordinateDialogFlow.value = false
    }
  }

  fun previousMonth() {
    selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(-1)
  }

  fun nextMonth() {
    selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(1)
  }

  fun jumpToCurrentMonth() {
    val tz = TimeZone.getTimeZone(uiState.value.location.timezoneId)
    val cal = Calendar.getInstance(tz)
    selectedMonthFlow.value = YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
  }

  fun selectDayDetail(day: DailyPrayerTimes?) {
    selectedDayDetailFlow.value = day
  }

  fun setCoordinateDialogVisible(visible: Boolean) {
    showCoordinateDialogFlow.value = visible
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch { prefsRepo.updateCalculationMethod(method, disableAuto = true) }
  }

  fun setAutoMethodFromGps(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.updateAutoMethodFromGps(enabled)
      val loc = uiState.value.location
      if (enabled && loc.hasCoordinates) {
        val recommended = CalculationMethod.recommendedForCoordinates(loc.latitude, loc.longitude)
        prefsRepo.updateCalculationMethod(recommended, disableAuto = false)
      }
    }
  }

  fun setAsrMethod(asrMethod: AsrJuristicMethod) {
    viewModelScope.launch { prefsRepo.updateAsrMethod(asrMethod) }
  }

  fun setHighLatitudeRule(rule: HighLatitudeRule) {
    viewModelScope.launch { prefsRepo.updateHighLatitudeRule(rule) }
  }

  fun setUse24HourFormat(use24Hour: Boolean) {
    viewModelScope.launch { prefsRepo.updateUse24HourFormat(use24Hour) }
  }

  fun setDhuhrOffsetMinutes(offset: Int) {
    viewModelScope.launch { prefsRepo.updateDhuhrOffsetMinutes(offset) }
  }

  fun buildShareableMonthlyText(): String {
    val state = uiState.value
    if (state.monthlyTimes.isEmpty()) return ""
    val use24 = state.settings.use24HourFormat
    val sb = StringBuilder()
    sb.appendLine("Mawaqit — Monthly Islamic Prayer Timetable")
    sb.appendLine("${state.selectedMonth.formattedLabel()} (${state.hijriSpanLabel})")
    sb.appendLine("Location: ${state.location.placeName}")
    sb.appendLine(
      "GPS: ${PrayerTimeCalculator.formatCoordinates(state.location.latitude, state.location.longitude)} | TZ: ${state.location.timezoneId}"
    )
    sb.appendLine(
      "Method: ${state.settings.method.displayName} | Asr: ${state.settings.asrMethod.displayName}"
    )
    sb.appendLine()
    sb.appendLine("Day          Fajr     Sunrise  Dhuhr    Asr      Maghrib  Isha")
    sb.appendLine("------------------------------------------------------------------")
    for (day in state.monthlyTimes) {
      val dateTag = String.format(Locale.US, "%02d %s", day.dayOfMonth, day.dayOfWeekShort)
      val f = PrayerTimeCalculator.formatMinutes(day.fajrMinutes, use24).padEnd(8)
      val s = PrayerTimeCalculator.formatMinutes(day.sunriseMinutes, use24).padEnd(8)
      val d = PrayerTimeCalculator.formatMinutes(day.dhuhrMinutes, use24).padEnd(8)
      val a = PrayerTimeCalculator.formatMinutes(day.asrMinutes, use24).padEnd(8)
      val m = PrayerTimeCalculator.formatMinutes(day.maghribMinutes, use24).padEnd(8)
      val i = PrayerTimeCalculator.formatMinutes(day.ishaMinutes, use24)
      sb.appendLine("${dateTag.padEnd(12)} $f $s $d $a $m $i")
    }
    return sb.toString()
  }

  fun suggestedPdfFileName(): String {
    val state = uiState.value
    return MonthlyPrayerPdfGenerator.buildDefaultFileName(
      monthLabel = state.selectedMonth.formattedLabel(),
      placeName = state.location.placeName,
    )
  }

  fun downloadMonthlyPdf(
    onSaved: (Uri, String) -> Unit,
    onNeedSafPicker: (String) -> Unit,
    onError: (String) -> Unit,
  ) {
    val state = uiState.value
    if (state.monthlyTimes.isEmpty() || isExportingPdfFlow.value) return
    val fileName = suggestedPdfFileName()
    val app = getApplication<Application>()

    viewModelScope.launch {
      isExportingPdfFlow.value = true
      try {
        val savedUri =
          withContext(Dispatchers.IO) {
            MonthlyPrayerPdfGenerator.saveDirectlyToDownloadsIfSupported(
              context = app,
              fileName = fileName,
              monthLabel = state.selectedMonth.formattedLabel(),
              hijriSpanLabel = state.hijriSpanLabel,
              location = state.location,
              settings = state.settings,
              qiblaInfo = state.qiblaInfo,
              monthlyTimes = state.monthlyTimes,
            )
          }
        if (savedUri != null) {
          onSaved(savedUri, fileName)
        } else {
          onNeedSafPicker(fileName)
        }
      } catch (e: Exception) {
        onError(e.message ?: "Failed to generate PDF document.")
      } finally {
        isExportingPdfFlow.value = false
      }
    }
  }

  fun saveMonthlyPdfToUri(
    uri: Uri,
    fileName: String,
    onSaved: (Uri, String) -> Unit,
    onError: (String) -> Unit,
  ) {
    val state = uiState.value
    if (state.monthlyTimes.isEmpty()) return
    val app = getApplication<Application>()

    viewModelScope.launch {
      isExportingPdfFlow.value = true
      try {
        withContext(Dispatchers.IO) {
          val stream =
            app.contentResolver.openOutputStream(uri)
              ?: throw IllegalStateException("Unable to open destination file.")
          stream.use { out ->
            MonthlyPrayerPdfGenerator.writePdfToStream(
              outputStream = out,
              monthLabel = state.selectedMonth.formattedLabel(),
              hijriSpanLabel = state.hijriSpanLabel,
              location = state.location,
              settings = state.settings,
              qiblaInfo = state.qiblaInfo,
              monthlyTimes = state.monthlyTimes,
            )
          }
        }
        onSaved(uri, fileName)
      } catch (e: Exception) {
        onError(e.message ?: "Failed to save PDF document.")
      } finally {
        isExportingPdfFlow.value = false
      }
    }
  }

  fun shareMonthlyPdf(
    onShareReady: (Uri, String) -> Unit,
    onError: (String) -> Unit,
  ) {
    val state = uiState.value
    if (state.monthlyTimes.isEmpty() || isExportingPdfFlow.value) return
    val fileName = suggestedPdfFileName()
    val app = getApplication<Application>()

    viewModelScope.launch {
      isExportingPdfFlow.value = true
      try {
        val uri =
          withContext(Dispatchers.IO) {
            MonthlyPrayerPdfGenerator.createShareablePdfUri(
              context = app,
              fileName = fileName,
              monthLabel = state.selectedMonth.formattedLabel(),
              hijriSpanLabel = state.hijriSpanLabel,
              location = state.location,
              settings = state.settings,
              qiblaInfo = state.qiblaInfo,
              monthlyTimes = state.monthlyTimes,
            )
          }
        onShareReady(uri, fileName)
      } catch (e: Exception) {
        onError(e.message ?: "Failed to prepare PDF for sharing.")
      } finally {
        isExportingPdfFlow.value = false
      }
    }
  }
}
