package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.PrayerViewModel
import com.example.ui.components.ManualLocationDialog
import com.example.ui.screens.MonthlyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.MawaqitTheme

const val ROUTE_MONTHLY = "monthly"
const val ROUTE_TODAY = "today"
const val ROUTE_SETTINGS = "settings"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val NAV_ITEMS =
  listOf(
    NavDestinationItem(
      route = ROUTE_MONTHLY,
      labelRes = R.string.nav_monthly,
      selectedIcon = Icons.Filled.CalendarMonth,
      unselectedIcon = Icons.Outlined.CalendarMonth,
      testTag = "nav_monthly",
    ),
    NavDestinationItem(
      route = ROUTE_TODAY,
      labelRes = R.string.nav_today,
      selectedIcon = Icons.Filled.Schedule,
      unselectedIcon = Icons.Outlined.Schedule,
      testTag = "nav_today",
    ),
    NavDestinationItem(
      route = ROUTE_SETTINGS,
      labelRes = R.string.nav_settings,
      selectedIcon = Icons.Filled.Tune,
      unselectedIcon = Icons.Outlined.Tune,
      testTag = "nav_settings",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { MawaqitTheme { MawaqitApp() } }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MawaqitApp(viewModel: PrayerViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val compassState by viewModel.compassState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: ROUTE_MONTHLY
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val openPdfUri: (Uri) -> Unit = { uri ->
    val viewIntent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    try {
      context.startActivity(viewIntent)
    } catch (_: ActivityNotFoundException) {
      scope.launch {
        snackbarHostState.showSnackbar("Saved to Downloads. No PDF viewer app installed.")
      }
    }
  }

  val onPdfSaved: (Uri, String) -> Unit = { uri, fileName ->
    scope.launch {
      val result =
        snackbarHostState.showSnackbar(
          message = "Saved $fileName",
          actionLabel = "Open",
          duration = SnackbarDuration.Long,
        )
      if (result == SnackbarResult.ActionPerformed) {
        openPdfUri(uri)
      }
    }
  }

  val onPdfError: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
      val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      viewModel.onPermissionResult(fineGranted || coarseGranted)
    }

  val requestGpsPermission: () -> Unit = {
    locationPermissionLauncher.launch(
      arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
      )
    )
  }

  val navigateToTab: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          },
          colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface
            ),
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            NAV_ITEMS.forEach { item ->
              val selected = currentRoute == item.route
              val label = stringResource(item.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail {
            NAV_ITEMS.forEach { item ->
              val selected = currentRoute == item.route
              val label = stringResource(item.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = ROUTE_MONTHLY,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable(ROUTE_MONTHLY) {
            MonthlyScreen(
              uiState = uiState,
              onRequestGpsPermission = requestGpsPermission,
              onRefreshGps = viewModel::refreshGpsLocation,
              onOpenManualCoords = { viewModel.setCoordinateDialogVisible(true) },
              onPreviousMonth = viewModel::previousMonth,
              onNextMonth = viewModel::nextMonth,
              onJumpToCurrentMonth = viewModel::jumpToCurrentMonth,
              onSelectDay = viewModel::selectDayDetail,
              onDownloadPdf = { onNeedSafPicker ->
                viewModel.downloadMonthlyPdf(
                  onSaved = onPdfSaved,
                  onNeedSafPicker = onNeedSafPicker,
                  onError = onPdfError,
                )
              },
              onSavePdfToUri = { uri, fileName ->
                viewModel.saveMonthlyPdfToUri(
                  uri = uri,
                  fileName = fileName,
                  onSaved = onPdfSaved,
                  onError = onPdfError,
                )
              },
              onSharePdf = {
                viewModel.shareMonthlyPdf(
                  onShareReady = { uri, fileName ->
                    val shareIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                    context.startActivity(
                      Intent.createChooser(shareIntent, "Share Monthly Prayer PDF")
                    )
                  },
                  onError = onPdfError,
                )
              },
              suggestedPdfFileName = viewModel::suggestedPdfFileName,
            )
          }

          composable(ROUTE_TODAY) {
            TodayScreen(
              uiState = uiState,
              compassState = compassState,
              onRequestGpsPermission = requestGpsPermission,
              onRefreshGps = viewModel::refreshGpsLocation,
              onOpenManualCoords = { viewModel.setCoordinateDialogVisible(true) },
            )
          }

          composable(ROUTE_SETTINGS) {
            SettingsScreen(
              settings = uiState.settings,
              onSetAutoMethod = viewModel::setAutoMethodFromGps,
              onSelectMethod = viewModel::setCalculationMethod,
              onSelectAsrMethod = viewModel::setAsrMethod,
              onSelectHighLatitudeRule = viewModel::setHighLatitudeRule,
              onSetUse24Hour = viewModel::setUse24HourFormat,
              onSetDhuhrOffset = viewModel::setDhuhrOffsetMinutes,
            )
          }
        }
      }
    }
  }

  if (uiState.showCoordinateDialog) {
    ManualLocationDialog(
      currentLocation = uiState.location,
      onDismiss = { viewModel.setCoordinateDialogVisible(false) },
      onApply = viewModel::applyManualCoordinates,
      onUseLiveGps = {
        if (uiState.hasLocationPermission) {
          viewModel.refreshGpsLocation()
        } else {
          requestGpsPermission()
        }
      },
    )
  }
}
