package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.OfflineCityGazetteer
import com.example.domain.model.UserLocation
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualLocationDialog(
  currentLocation: UserLocation,
  onDismiss: () -> Unit,
  onApply: (latitude: Double, longitude: Double, label: String, timezoneId: String) -> Unit,
  onUseLiveGps: () -> Unit,
) {
  var cityQuery by remember { mutableStateOf("") }
  var latText by remember {
    mutableStateOf(
      if (currentLocation.hasCoordinates) String.format("%.4f", currentLocation.latitude) else ""
    )
  }
  var lonText by remember {
    mutableStateOf(
      if (currentLocation.hasCoordinates) String.format("%.4f", currentLocation.longitude) else ""
    )
  }
  var placeText by remember { mutableStateOf(currentLocation.placeName) }
  var selectedTzId by remember {
    mutableStateOf(currentLocation.timezoneId.ifBlank { TimeZone.getDefault().id })
  }
  var tzExpanded by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val filteredCities = remember(cityQuery) { OfflineCityGazetteer.search(cityQuery) }

  val commonTimezones = remember {
    val deviceTz = TimeZone.getDefault().id
    (listOf(deviceTz) + OfflineCityGazetteer.cities.map { it.timezoneId }).distinct()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = stringResource(R.string.manual_coords_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = cityQuery,
          onValueChange = { cityQuery = it },
          label = { Text("Search offline city directory (110+ cities)") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("offline_city_search_input"),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          filteredCities.forEach { city ->
            FilterChip(
              selected = placeText == city.displayLabel,
              onClick = {
                latText = city.latitude.toString()
                lonText = city.longitude.toString()
                placeText = city.displayLabel
                selectedTzId = city.timezoneId
                errorMsg = null
              },
              label = { Text(city.name, style = MaterialTheme.typography.labelMedium) },
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = latText,
            onValueChange = {
              latText = it
              errorMsg = null
            },
            label = { Text(stringResource(R.string.latitude_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("manual_lat_input"),
          )
          OutlinedTextField(
            value = lonText,
            onValueChange = {
              lonText = it
              errorMsg = null
            },
            label = { Text(stringResource(R.string.longitude_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("manual_lon_input"),
          )
        }

        OutlinedTextField(
          value = placeText,
          onValueChange = { placeText = it },
          label = { Text(stringResource(R.string.place_label)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("manual_place_input"),
        )

        ExposedDropdownMenuBox(
          expanded = tzExpanded,
          onExpandedChange = { tzExpanded = !tzExpanded },
        ) {
          OutlinedTextField(
            value = selectedTzId,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.timezone_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tzExpanded) },
            modifier =
              Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("manual_tz_selector"),
          )
          ExposedDropdownMenu(expanded = tzExpanded, onDismissRequest = { tzExpanded = false }) {
            commonTimezones.forEach { tzId ->
              DropdownMenuItem(
                text = { Text(tzId) },
                onClick = {
                  selectedTzId = tzId
                  tzExpanded = false
                },
              )
            }
          }
        }

        if (errorMsg != null) {
          Text(
            text = errorMsg ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }

        Spacer(modifier = Modifier.height(2.dp))
        TextButton(
          onClick = {
            onUseLiveGps()
            onDismiss()
          },
          modifier = Modifier.fillMaxWidth().testTag("switch_to_live_gps_button"),
        ) {
          Text(stringResource(R.string.use_live_gps))
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val lat = latText.trim().replace(',', '.').toDoubleOrNull()
          val lon = lonText.trim().replace(',', '.').toDoubleOrNull()
          when {
            lat == null || lat < -90.0 || lat > 90.0 -> {
              errorMsg = "Enter a valid latitude between -90 and +90."
            }
            lon == null || lon < -180.0 || lon > 180.0 -> {
              errorMsg = "Enter a valid longitude between -180 and +180."
            }
            else -> {
              val tz =
                if (selectedTzId.isBlank()) {
                  val estHours = (lon / 15.0).roundToInt().coerceIn(-12, 14)
                  val sign = if (estHours >= 0) "+" else ""
                  "GMT$sign$estHours"
                } else {
                  selectedTzId
                }
              onApply(lat, lon, placeText, tz)
            }
          }
        },
        modifier = Modifier.testTag("apply_manual_coords_button"),
      ) {
        Text(stringResource(R.string.apply_coordinates))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_manual_coords_button")) {
        Text(stringResource(R.string.cancel))
      }
    },
  )
}
