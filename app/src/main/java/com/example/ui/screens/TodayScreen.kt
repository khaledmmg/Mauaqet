package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.location.CompassState
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.PrayerName
import com.example.domain.model.QiblaInfo
import com.example.ui.PrayerUiState
import com.example.ui.theme.CoordinateMonoStyle
import com.example.ui.theme.CountdownMonoStyle
import com.example.ui.theme.LocalSanctuaryColors
import com.example.ui.theme.TabularTimeStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TodayScreen(
  uiState: PrayerUiState,
  compassState: CompassState,
  onRequestGpsPermission: () -> Unit,
  onRefreshGps: () -> Unit,
  onOpenManualCoords: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val today = uiState.todayTimes
    if (!uiState.location.hasCoordinates || today == null) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "No Coordinates Set",
          style = MaterialTheme.typography.headlineMedium,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text =
            "Enable GPS or enter your coordinates to view today's live prayer countdown and Qibla direction.",
          style = MaterialTheme.typography.bodyLarge,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = {
            if (uiState.hasLocationPermission) onRefreshGps() else onRequestGpsPermission()
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("today_enable_gps"),
        ) {
          Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.enable_gps))
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = onOpenManualCoords,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("today_manual_coords"),
        ) {
          Icon(
            Icons.Outlined.EditLocationAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Enter Coordinates")
        }
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      ) {
        item(key = "today_header") {
          TodayHeroCountdownCard(
            placeName = uiState.location.placeName,
            today = today,
            nextPrayer = uiState.nextPrayer,
            use24Hour = uiState.settings.use24HourFormat,
          )
        }

        item(key = "prayer_list") {
          DailyPrayerStackCard(
            today = today,
            nextPrayer = uiState.nextPrayer,
            use24Hour = uiState.settings.use24HourFormat,
          )
        }

        item(key = "night_milestones") {
          NightMilestonesCard(today = today, use24Hour = uiState.settings.use24HourFormat)
        }

        val qibla = uiState.qiblaInfo
        if (qibla != null) {
          item(key = "qibla_compass") {
            QiblaCompassCard(qibla = qibla, compass = compassState)
          }
        }
      }
    }
  }
}

@Composable
private fun TodayHeroCountdownCard(
  placeName: String,
  today: DailyPrayerTimes,
  nextPrayer: NextPrayerInfo?,
  use24Hour: Boolean,
) {
  val sanctuary = LocalSanctuaryColors.current
  val animatedProgress by
    animateFloatAsState(
      targetValue = nextPrayer?.progressFraction ?: 0f,
      animationSpec = spring(),
      label = "prayer_progress",
    )

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = sanctuary.heroBackground),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = placeName,
          style = MaterialTheme.typography.titleMedium,
          color = sanctuary.heroText,
        )
        Text(
          text = "${today.hijriDate.day} ${today.hijriDate.monthName} ${today.hijriDate.year} AH",
          style = MaterialTheme.typography.labelMedium,
          color = sanctuary.heroGold,
        )
      }

      if (nextPrayer != null) {
        Text(
          text =
            if (nextPrayer.isTomorrow) "Upcoming Tomorrow • ${nextPrayer.prayer.label}"
            else "Next Prayer • ${nextPrayer.prayer.label} (${nextPrayer.prayer.arabicLabel})",
          style = MaterialTheme.typography.bodyMedium,
          color = sanctuary.heroMutedText,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Text(
            text = PrayerTimeCalculator.formatCountdown(nextPrayer.remainingSeconds),
            style = CountdownMonoStyle,
            color = sanctuary.heroText,
          )
          Text(
            text =
              PrayerTimeCalculator.formatMinutes(nextPrayer.targetMinutesTodayOrTomorrow, use24Hour),
            style = MaterialTheme.typography.titleLarge,
            color = sanctuary.heroGold,
          )
        }

        LinearProgressIndicator(
          progress = { animatedProgress },
          color = sanctuary.heroGold,
          trackColor = sanctuary.heroMutedText.copy(alpha = 0.25f),
          modifier = Modifier.fillMaxWidth().height(6.dp),
        )
      }
    }
  }
}

@Composable
private fun DailyPrayerStackCard(
  today: DailyPrayerTimes,
  nextPrayer: NextPrayerInfo?,
  use24Hour: Boolean,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "${today.dayOfWeekFull}, ${today.dayOfMonth}",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      )

      PrayerName.entries.forEach { prayer ->
        val isNext = nextPrayer != null && !nextPrayer.isTomorrow && nextPrayer.prayer == prayer
        val containerColor =
          if (isNext) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface
        val contentColor =
          if (isNext) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface

        Surface(
          color = containerColor,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("today_prayer_${prayer.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = iconForPrayer(prayer),
                contentDescription = null,
                tint =
                  if (isNext) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
              Column {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = prayer.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                  )
                  Text(
                    text = prayer.arabicLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isNext) {
                  Text(
                    text = "Next upcoming",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            Text(
              text = PrayerTimeCalculator.formatMinutes(today.timeFor(prayer), use24Hour),
              style = TabularTimeStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
              color = if (isNext) MaterialTheme.colorScheme.primary else contentColor,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NightMilestonesCard(today: DailyPrayerTimes, use24Hour: Boolean) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Islamic Midnight",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = PrayerTimeCalculator.formatMinutes(today.midnightMinutes, use24Hour),
          style = TabularTimeStyle.copy(fontSize = 17.sp),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "Last Third of Night (Tahajjud)",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = PrayerTimeCalculator.formatMinutes(today.lastThirdNightMinutes, use24Hour),
          style = TabularTimeStyle.copy(fontSize = 17.sp),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun QiblaCompassCard(qibla: QiblaInfo, compass: CompassState) {
  val sanctuary = LocalSanctuaryColors.current
  val primaryColor = MaterialTheme.colorScheme.primary
  val outlineColor = MaterialTheme.colorScheme.outline
  val goldColor = sanctuary.goldAccent

  val dialRotation by
    animateFloatAsState(
      targetValue = -(compass.azimuthDegrees ?: 0f),
      animationSpec = spring(),
      label = "compass_dial_rotation",
    )

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val radius = size.minDimension / 2f - 4.dp.toPx()
          val center = Offset(size.width / 2f, size.height / 2f)

          drawCircle(
            color = outlineColor.copy(alpha = 0.45f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
          )

          rotate(degrees = dialRotation, pivot = center) {
            // North tick
            drawLine(
              color = primaryColor,
              start = Offset(center.x, center.y - radius + 2.dp.toPx()),
              end = Offset(center.x, center.y - radius + 12.dp.toPx()),
              strokeWidth = 3.dp.toPx(),
              cap = StrokeCap.Round,
            )

            // Qibla needle pointing along bearing from North
            val angleRad = Math.toRadians(qibla.bearingDegrees - 90.0)
            val tipX = center.x + (radius - 10.dp.toPx()) * cos(angleRad).toFloat()
            val tipY = center.y + (radius - 10.dp.toPx()) * sin(angleRad).toFloat()
            drawLine(
              color = goldColor,
              start = center,
              end = Offset(tipX, tipY),
              strokeWidth = 4.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawCircle(color = goldColor, radius = 5.dp.toPx(), center = Offset(tipX, tipY))
          }
          drawCircle(color = primaryColor, radius = 4.dp.toPx(), center = center)
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Qibla Direction",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "${qibla.bearingDegrees.roundToInt()}° ${qibla.cardinalDirection} from True North",
          style = CoordinateMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text =
            String.format(Locale.US, "%,.0f km to Makkah", qibla.distanceKm),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text =
            if (compass.isAvailable && compass.azimuthDegrees != null) {
              "Live compass active (${compass.azimuthDegrees.roundToInt()}° heading)"
            } else {
              "Compass sensor inactive — align N to True North"
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private fun iconForPrayer(prayer: PrayerName): ImageVector =
  when (prayer) {
    PrayerName.FAJR -> Icons.Outlined.WbTwilight
    PrayerName.SUNRISE -> Icons.Outlined.WbSunny
    PrayerName.DHUHR -> Icons.Outlined.LightMode
    PrayerName.ASR -> Icons.Outlined.BrightnessMedium
    PrayerName.MAGHRIB -> Icons.Outlined.NightsStay
    PrayerName.ISHA -> Icons.Outlined.Bedtime
  }
