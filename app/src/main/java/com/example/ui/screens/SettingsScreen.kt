package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.PrayerSettings

@Composable
fun SettingsScreen(
  settings: PrayerSettings,
  onSetAutoMethod: (Boolean) -> Unit,
  onSelectMethod: (CalculationMethod) -> Unit,
  onSelectAsrMethod: (AsrJuristicMethod) -> Unit,
  onSelectHighLatitudeRule: (HighLatitudeRule) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  onSetDhuhrOffset: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
    ) {
      item(key = "display_prefs") {
        SettingsSectionCard(title = "Display & Adjustments") {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSetUse24Hour(!settings.use24HourFormat) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("24-Hour Time Format", style = MaterialTheme.typography.titleSmall)
              Text(
                "Display times as 17:42 instead of 5:42 PM",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.use24HourFormat,
              onCheckedChange = onSetUse24Hour,
              modifier = Modifier.testTag("toggle_24h_switch"),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Dhuhr Safety Margin", style = MaterialTheme.typography.titleSmall)
              Text(
                "Minutes added after true solar zenith (+${settings.dhuhrOffsetMinutes} min)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { onSetDhuhrOffset((settings.dhuhrOffsetMinutes - 1).coerceAtLeast(0)) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("dhuhr_offset_minus"),
              ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease Dhuhr margin")
              }
              Text(
                text = "+${settings.dhuhrOffsetMinutes}m",
                style = MaterialTheme.typography.titleSmall,
              )
              IconButton(
                onClick = { onSetDhuhrOffset((settings.dhuhrOffsetMinutes + 1).coerceAtMost(5)) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("dhuhr_offset_plus"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase Dhuhr margin")
              }
            }
          }
        }
      }

      item(key = "asr_method") {
        SettingsSectionCard(title = "Asr Juristic Method") {
          AsrJuristicMethod.entries.forEach { asr ->
            val selected = settings.asrMethod == asr
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectAsrMethod(asr) }
                  .padding(vertical = 8.dp)
                  .testTag("asr_option_${asr.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = selected, onClick = { onSelectAsrMethod(asr) })
              Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(asr.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                  asr.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      item(key = "calc_methods") {
        SettingsSectionCard(title = "Calculation Authority") {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSetAutoMethod(!settings.autoMethodFromGps) }
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Auto-Select by GPS Region", style = MaterialTheme.typography.titleSmall)
              Text(
                "Automatically match regional convention from your GPS coordinates",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.autoMethodFromGps,
              onCheckedChange = onSetAutoMethod,
              modifier = Modifier.testTag("toggle_auto_method_switch"),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(6.dp))

          CalculationMethod.entries.forEach { method ->
            val selected = settings.method == method
            val ishaSpec =
              if (method.ishaIntervalMinutes != null) "${method.ishaIntervalMinutes} min after Maghrib"
              else "Isha ${method.ishaAngle}°"
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectMethod(method) }
                  .padding(vertical = 8.dp)
                  .testTag("method_option_${method.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = selected, onClick = { onSelectMethod(method) })
              Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(method.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                  "Fajr ${method.fajrAngle}° • $ishaSpec • ${method.regionHint}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      item(key = "high_lat") {
        SettingsSectionCard(title = "High-Latitude Twilight Rule") {
          HighLatitudeRule.entries.forEach { rule ->
            val selected = settings.highLatitudeRule == rule
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectHighLatitudeRule(rule) }
                  .padding(vertical = 8.dp)
                  .testTag("high_lat_option_${rule.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = selected, onClick = { onSelectHighLatitudeRule(rule) })
              Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(rule.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                  rule.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      item(key = "bottom_pad") { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
