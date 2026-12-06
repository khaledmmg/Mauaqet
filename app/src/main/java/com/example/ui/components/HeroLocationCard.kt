package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.calculator.PrayerTimeCalculator
import com.example.domain.model.LocationSource
import com.example.domain.model.NextPrayerInfo
import com.example.domain.model.QiblaInfo
import com.example.domain.model.UserLocation
import com.example.ui.theme.CoordinateMonoStyle
import com.example.ui.theme.LocalSanctuaryColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroLocationCard(
  location: UserLocation,
  nextPrayer: NextPrayerInfo?,
  qiblaInfo: QiblaInfo?,
  use24Hour: Boolean,
  isRefreshingGps: Boolean,
  onRefreshGps: () -> Unit,
  onOpenManualCoords: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sanctuary = LocalSanctuaryColors.current
  val shape = RoundedCornerShape(24.dp)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(sanctuary.heroBackground)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_celestial_horizon_1796564457503),
      contentDescription = stringResource(R.string.hero_banner_desc),
      contentScale = ContentScale.Crop,
      alpha = 0.55f,
      modifier = Modifier.matchParentSize(),
    )

    Box(
      modifier =
        Modifier.matchParentSize()
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  sanctuary.heroBackground.copy(alpha = 0.92f),
                  sanctuary.heroBackground.copy(alpha = 0.72f),
                  sanctuary.heroBackground.copy(alpha = 0.48f),
                )
            )
          )
    )

    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = sanctuary.heroGold.copy(alpha = 0.18f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector =
                  if (location.source == LocationSource.GPS) Icons.Rounded.GpsFixed
                  else Icons.Outlined.EditLocationAlt,
                contentDescription = null,
                tint = sanctuary.heroGold,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  if (location.source == LocationSource.GPS) "LIVE GPS" else "CUSTOM COORDS",
                style = MaterialTheme.typography.labelSmall,
                color = sanctuary.heroGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.12f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.OfflinePin,
                contentDescription = null,
                tint = sanctuary.heroText,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "OFFLINE",
                style = MaterialTheme.typography.labelSmall,
                color = sanctuary.heroText,
              )
            }
          }
        }

        if (qiblaInfo != null) {
          Surface(
            color = Color.White.copy(alpha = 0.12f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Explore,
                contentDescription = null,
                tint = sanctuary.heroText,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Qibla ${qiblaInfo.bearingDegrees.roundToInt()}° ${qiblaInfo.cardinalDirection}",
                style = MaterialTheme.typography.labelSmall,
                color = sanctuary.heroText,
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = location.placeName.ifBlank { "Global Position" },
          style = MaterialTheme.typography.headlineMedium,
          color = sanctuary.heroText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${PrayerTimeCalculator.formatCoordinates(location.latitude, location.longitude)}  •  ${location.timezoneId}",
          style = CoordinateMonoStyle,
          color = sanctuary.heroMutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (nextPrayer != null) {
        Surface(
          color = Color.Black.copy(alpha = 0.25f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text =
                  if (nextPrayer.isTomorrow) "Next: ${nextPrayer.prayer.label} (Tomorrow)"
                  else "Next: ${nextPrayer.prayer.label} (${nextPrayer.prayer.arabicLabel})",
                style = MaterialTheme.typography.labelMedium,
                color = sanctuary.heroGold,
              )
              Text(
                text =
                  "At ${PrayerTimeCalculator.formatMinutes(nextPrayer.targetMinutesTodayOrTomorrow, use24Hour)}",
                style = MaterialTheme.typography.bodySmall,
                color = sanctuary.heroMutedText,
              )
            }
            Text(
              text = PrayerTimeCalculator.formatCountdown(nextPrayer.remainingSeconds),
              style = CoordinateMonoStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize, fontWeight = FontWeight.Bold),
              color = sanctuary.heroText,
            )
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onRefreshGps,
          enabled = !isRefreshingGps,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = sanctuary.heroGold,
              contentColor = sanctuary.heroBackground,
            ),
          modifier = Modifier.height(40.dp).testTag("refresh_gps_button"),
        ) {
          if (isRefreshingGps) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = sanctuary.heroBackground,
            )
          } else {
            Icon(
              imageVector = Icons.Outlined.MyLocation,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isRefreshingGps) "Locating..." else stringResource(R.string.refresh_gps),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        FilledTonalButton(
          onClick = onOpenManualCoords,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.16f),
              contentColor = sanctuary.heroText,
            ),
          modifier = Modifier.height(40.dp).testTag("open_manual_coords_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.EditLocationAlt,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.enter_coordinates),
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }
  }
}
