package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerName
import com.example.ui.GpsBannerIssue
import com.example.ui.PrayerUiState
import com.example.ui.components.HeroLocationCard
import com.example.ui.theme.CoordinateMonoStyle
import com.example.ui.theme.LocalSanctuaryColors
import com.example.ui.theme.TabularTimeStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyScreen(
  uiState: PrayerUiState,
  onRequestGpsPermission: () -> Unit,
  onRefreshGps: () -> Unit,
  onOpenManualCoords: () -> Unit,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onJumpToCurrentMonth: () -> Unit,
  onSelectDay: (DailyPrayerTimes?) -> Unit,
  onDownloadPdf: (onNeedSafPicker: (String) -> Unit) -> Unit,
  onSavePdfToUri: (Uri, String) -> Unit,
  onSharePdf: () -> Unit,
  suggestedPdfFileName: () -> String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val listState = rememberLazyListState()
  val createPdfLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
      if (uri != null) {
        onSavePdfToUri(uri, suggestedPdfFileName())
      }
    }

  val todayIndex = uiState.monthlyTimes.indexOfFirst { it.isToday }
  LaunchedEffect(uiState.selectedMonth, uiState.location.latitude, uiState.location.longitude) {
    if (todayIndex > 2) {
      listState.scrollToItem((todayIndex - 2).coerceAtLeast(0))
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    if (!uiState.location.hasCoordinates) {
      LocationOnboardingView(
        issue = uiState.gpsIssue,
        errorMessage = uiState.gpsErrorMessage,
        isRefreshing = uiState.isRefreshingGps,
        onEnableGps = {
          if (uiState.hasLocationPermission) onRefreshGps() else onRequestGpsPermission()
        },
        onEnterManual = onOpenManualCoords,
        modifier = Modifier.widthIn(max = 560.dp).padding(20.dp),
      )
    } else {
      LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
      ) {
        item(key = "hero") {
          HeroLocationCard(
            location = uiState.location,
            nextPrayer = uiState.nextPrayer,
            qiblaInfo = uiState.qiblaInfo,
            use24Hour = uiState.settings.use24HourFormat,
            isRefreshingGps = uiState.isRefreshingGps,
            onRefreshGps = {
              if (uiState.hasLocationPermission) onRefreshGps() else onRequestGpsPermission()
            },
            onOpenManualCoords = onOpenManualCoords,
          )
        }

        if (uiState.gpsIssue != GpsBannerIssue.NONE) {
          item(key = "gps_issue_banner") {
            GpsWarningStrip(
              issue = uiState.gpsIssue,
              errorMessage = uiState.gpsErrorMessage,
              onAction = {
                if (uiState.hasLocationPermission) onRefreshGps() else onRequestGpsPermission()
              },
            )
          }
        }

        item(key = "month_controls") {
          MonthSelectorCard(
            monthLabel = uiState.selectedMonth.formattedLabel(),
            hijriSpanLabel = uiState.hijriSpanLabel,
            methodSummary =
              "${uiState.settings.method.shortName} • ${if (uiState.settings.asrMethod.shadowFactor > 1.5) "Hanafi" else "Standard"}",
            showJumpToday = uiState.monthlyTimes.none { it.isToday },
            isExportingPdf = uiState.isExportingPdf,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onJumpToCurrentMonth = onJumpToCurrentMonth,
            onDownloadPdf = {
              onDownloadPdf { fileName -> createPdfLauncher.launch(fileName) }
            },
            onSharePdf = onSharePdf,
          )
        }

        item(key = "table_header") {
          MonthlyTableHeader()
        }

        items(
          items = uiState.monthlyTimes,
          key = { "${it.year}-${it.month}-${it.dayOfMonth}" },
        ) { day ->
          MonthlyDayRow(
            day = day,
            use24Hour = uiState.settings.use24HourFormat,
            onClick = { onSelectDay(day) },
          )
        }

        item(key = "footer_space") {
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }

  val selectedDay = uiState.selectedDayDetail
  if (selectedDay != null) {
    ModalBottomSheet(onDismissRequest = { onSelectDay(null) }) {
      DayDetailSheetContent(
        day = selectedDay,
        placeName = uiState.location.placeName,
        use24Hour = uiState.settings.use24HourFormat,
        methodName = uiState.settings.method.displayName,
      )
    }
  }
}

@Composable
private fun LocationOnboardingView(
  issue: GpsBannerIssue,
  errorMessage: String?,
  isRefreshing: Boolean,
  onEnableGps: () -> Unit,
  onEnterManual: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxSize(),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector =
                if (issue == GpsBannerIssue.LOCATION_SERVICES_OFF) Icons.Outlined.LocationOff
                else Icons.Outlined.MyLocation,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(32.dp),
            )
          }
        }

        Text(
          text = stringResource(R.string.gps_permission_title),
          style = MaterialTheme.typography.headlineMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
          text =
            when {
              errorMessage != null -> errorMessage
              issue == GpsBannerIssue.LOCATION_SERVICES_OFF ->
                stringResource(R.string.gps_disabled_hint)
              else -> stringResource(R.string.gps_permission_body)
            },
          style = MaterialTheme.typography.bodyLarge,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
          onClick = onEnableGps,
          enabled = !isRefreshing,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("enable_gps_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.MyLocation,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(if (isRefreshing) "Locating GPS..." else stringResource(R.string.enable_gps))
        }

        OutlinedButton(
          onClick = onEnterManual,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("onboarding_manual_coords_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.EditLocationAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Enter Coordinates or Pick City")
        }
      }
    }
  }
}

@Composable
private fun GpsWarningStrip(
  issue: GpsBannerIssue,
  errorMessage: String?,
  onAction: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text =
          errorMessage
            ?: if (issue == GpsBannerIssue.LOCATION_SERVICES_OFF) {
              stringResource(R.string.gps_disabled_hint)
            } else {
              "Grant GPS permission for automatic location updates."
            },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.weight(1f),
      )
      TextButton(onClick = onAction, modifier = Modifier.testTag("gps_banner_fix_button")) {
        Text("Retry")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthSelectorCard(
  monthLabel: String,
  hijriSpanLabel: String,
  methodSummary: String,
  showJumpToday: Boolean,
  isExportingPdf: Boolean,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onJumpToCurrentMonth: () -> Unit,
  onDownloadPdf: () -> Unit,
  onSharePdf: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onPreviousMonth,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_month_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.prev_month),
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = monthLabel,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = hijriSpanLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onNextMonth,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("next_month_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(R.string.next_month),
          )
        }
      }

      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = methodSummary,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.align(Alignment.CenterVertically),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (showJumpToday) {
            TextButton(
              onClick = onJumpToCurrentMonth,
              modifier = Modifier.testTag("jump_today_month_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Today", style = MaterialTheme.typography.labelMedium)
            }
          }

          FilledTonalButton(
            onClick = onDownloadPdf,
            enabled = !isExportingPdf,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.height(36.dp).testTag("download_pdf_button"),
          ) {
            if (isExportingPdf) {
              CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.PictureAsPdf,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isExportingPdf) "Saving..." else stringResource(R.string.download_pdf),
              style = MaterialTheme.typography.labelMedium,
            )
          }

          IconButton(
            onClick = onSharePdf,
            enabled = !isExportingPdf,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("share_schedule_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Share,
              contentDescription = stringResource(R.string.share_monthly_schedule),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MonthlyTableHeader() {
  Surface(
    color = MaterialTheme.colorScheme.primary,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
      val compact = maxWidth < 380.dp
      val labelSize = if (compact) 10.5.sp else 12.sp
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Day",
          style = MaterialTheme.typography.labelMedium.copy(fontSize = labelSize, fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.weight(1.15f),
        )
        listOf("Fajr", "Shuruq", "Dhuhr", "Asr", "Mghb", "Isha").forEach { col ->
          Text(
            text = col,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = labelSize, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun MonthlyDayRow(
  day: DailyPrayerTimes,
  use24Hour: Boolean,
  onClick: () -> Unit,
) {
  val sanctuary = LocalSanctuaryColors.current
  val containerColor =
    when {
      day.isToday -> MaterialTheme.colorScheme.primaryContainer
      day.isFriday -> sanctuary.fridayRowTint
      else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
  val textColor =
    if (day.isToday) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(12.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag("day_row_${day.dayOfMonth}"),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
      val compact = maxWidth < 380.dp
      val timeFontSize = if (compact) 11.sp else 12.5.sp
      val dayFontSize = if (compact) 11.5.sp else 13.sp

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1.15f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = String.format(Locale.US, "%02d", day.dayOfMonth),
              style =
                TabularTimeStyle.copy(
                  fontSize = dayFontSize,
                  fontWeight = if (day.isToday || day.isFriday) FontWeight.Bold else FontWeight.SemiBold,
                ),
              color = textColor,
            )
            Text(
              text = day.dayOfWeekShort,
              style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
              color =
                when {
                  day.isToday -> MaterialTheme.colorScheme.primary
                  day.isFriday -> sanctuary.goldAccent
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
              fontWeight = if (day.isToday || day.isFriday) FontWeight.Bold else FontWeight.Medium,
            )
          }
          Text(
            text = "${day.hijriDate.day} ${day.hijriDate.monthName.take(3)}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        listOf(
          day.fajrMinutes,
          day.sunriseMinutes,
          day.dhuhrMinutes,
          day.asrMinutes,
          day.maghribMinutes,
          day.ishaMinutes,
        ).forEachIndexed { idx, minutes ->
          Text(
            text = PrayerTimeCalculator.formatMinutesCompact(minutes, use24Hour),
            style =
              TabularTimeStyle.copy(
                fontSize = timeFontSize,
                fontWeight = if (day.isToday && idx != 1) FontWeight.Bold else FontWeight.Medium,
              ),
            color =
              if (idx == 1) MaterialTheme.colorScheme.onSurfaceVariant
              else textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun DayDetailSheetContent(
  day: DailyPrayerTimes,
  placeName: String,
  use24Hour: Boolean,
  methodName: String,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "${day.dayOfWeekFull}, ${day.dayOfMonth} • ${day.hijriDate.day} ${day.hijriDate.monthName} ${day.hijriDate.year} AH",
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "$placeName  •  $methodName  •  UTC${if (day.timezoneOffsetHours >= 0) "+" else ""}${day.timezoneOffsetHours}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    PrayerName.entries.forEach { prayer ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${prayer.label}  (${prayer.arabicLabel})",
          style = MaterialTheme.typography.titleMedium,
          color =
            if (prayer.isFard) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = PrayerTimeCalculator.formatMinutes(day.timeFor(prayer), use24Hour),
          style = CoordinateMonoStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "Islamic Midnight",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = PrayerTimeCalculator.formatMinutes(day.midnightMinutes, use24Hour),
          style = TabularTimeStyle.copy(fontSize = 15.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "Last Third of Night",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = PrayerTimeCalculator.formatMinutes(day.lastThirdNightMinutes, use24Hour),
          style = TabularTimeStyle.copy(fontSize = 15.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}
