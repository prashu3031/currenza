package com.example

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CurrencyPair
import com.example.ui.FxUiState
import com.example.ui.FxViewModel
import com.example.ui.components.AdvancedAnalyticsSheetContent
import com.example.ui.components.AlertsManagerSheetContent
import com.example.ui.components.CurrencyPickerContent
import com.example.ui.components.GlassNavItem
import com.example.ui.components.LiquidAuroraBackdrop
import com.example.ui.components.LiquidGlassFloatingDock
import com.example.ui.components.LiquidGlassOrbButton
import com.example.ui.components.SettingsSheetContent
import com.example.ui.components.ThemeStudioContent
import com.example.ui.components.WidgetStudioCard
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveHomeScreen
import com.example.data.local.ThemeFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import com.example.ui.theme.RupeePulseTheme
import com.example.widget.PinWidgetResult
import com.example.widget.RupeePulseWidgetProvider
import com.example.widget.WidgetSizeOption
import kotlinx.coroutines.launch

private enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    LIVE(R.string.nav_live, Icons.Rounded.ShowChart, Icons.Outlined.ShowChart, "nav_live"),
    CONVERT(R.string.nav_convert, Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz, "nav_convert"),
    HISTORY(R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
}

private enum class PickerPurpose {
    ACTIVE_BASE,
    ACTIVE_QUOTE,
    WIDGET_BASE,
    WIDGET_QUOTE,
    COMP_BASE,
    COMP_QUOTE,
    WATCHLIST_BASE,
    WATCHLIST_QUOTE,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            val fxViewModel: FxViewModel = viewModel()
            val uiState by fxViewModel.uiState.collectAsStateWithLifecycle()
            RupeePulseTheme(
                themeFamily = uiState.preferences.themeFamily,
                appearanceMode = uiState.preferences.appearanceMode,
                themePreset = uiState.preferences.appTheme,
            ) {
                RupeePulseApp(
                    viewModel = fxViewModel,
                    uiState = uiState,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RupeePulseApp(
    viewModel: FxViewModel,
    uiState: FxUiState,
) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LIVE) }
    var showWidgetSheet by rememberSaveable { mutableStateOf(false) }
    var showThemeSheet by rememberSaveable { mutableStateOf(false) }
    var showAlertsSheet by rememberSaveable { mutableStateOf(false) }
    var showAnalyticsSheet by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }
    var pickerPurpose by remember { mutableStateOf<PickerPurpose?>(null) }
    var pendingWatchlistBase by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current
    val systemIsDark = isSystemInDarkTheme()
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !tokens.isDark
            controller.isAppearanceLightNavigationBars = !tokens.isDark
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = currentDestination != AppDestination.LIVE) {
        currentDestination = AppDestination.LIVE
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissError()
        }
    }

    val handlePinWidget: (WidgetSizeOption) -> Unit = { sizeOption ->
        val result = RupeePulseWidgetProvider.requestPinWidget(context, sizeOption)
        scope.launch {
            when (result) {
                PinWidgetResult.Requested -> snackbarHostState.showSnackbar(
                    "Confirm on your launcher prompt to add the ${sizeOption.label} widget!"
                )
                PinWidgetResult.NotSupported -> snackbarHostState.showSnackbar(
                    "Long-press your home screen → Widgets → RupeePulse (${sizeOption.label}) to add it."
                )
            }
        }
    }

    val navItems = AppDestination.entries.map { dest ->
        GlassNavItem(
            label = stringResource(dest.labelRes),
            selectedIcon = dest.selectedIcon,
            unselectedIcon = dest.unselectedIcon,
            tag = dest.tag,
        )
    }

    LiquidAuroraBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp
            val useDockedBottomBar = !useNavRail && !tokens.navIsFloatingDock
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomContentPadding = when {
                useNavRail -> navBarBottom + 28.dp
                useDockedBottomBar -> if (tokens.showMaterialFab) 88.dp else 24.dp
                else -> navBarBottom + 136.dp
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                bottomBar = {
                    if (useDockedBottomBar) {
                        LiquidGlassFloatingDock(
                            items = navItems,
                            selectedIndex = currentDestination.ordinal,
                            onSelect = { idx -> currentDestination = AppDestination.entries[idx] },
                        )
                    }
                },
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = if (tokens.family == com.example.data.local.ThemeFamily.AMOLED_BLACK) FontWeight.ExtraBold else FontWeight.Bold,
                                        ),
                                        color = tokens.textPrimary,
                                    )
                                    Text(
                                        text = if (tokens.compactDensity) {
                                            "${uiState.selectedPair.slashLabel} // MARKET TERMINAL"
                                        } else {
                                            "${uiState.selectedPair.slashLabel} · Global Currency Intelligence"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = tokens.rateFontFamily,
                                            letterSpacing = if (tokens.compactDensity) 0.5.sp else 0.sp,
                                        ),
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            },
                        actions = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 6.dp),
                            ) {
                                LiquidGlassOrbButton(
                                    onClick = { showAlertsSheet = true },
                                    icon = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Manage target rate alerts",
                                    visualSize = 38.dp,
                                    iconSize = 18.dp,
                                    modifier = Modifier.testTag("topbar_alerts_button"),
                                )
                                LiquidGlassOrbButton(
                                    onClick = { showWidgetSheet = true },
                                    icon = Icons.Rounded.Widgets,
                                    contentDescription = stringResource(R.string.pin_widget_desc),
                                    visualSize = 38.dp,
                                    iconSize = 18.dp,
                                    modifier = Modifier.testTag("topbar_pin_widget_button"),
                                )
                                LiquidGlassOrbButton(
                                    onClick = { showSettingsSheet = true },
                                    icon = Icons.Rounded.Settings,
                                    contentDescription = "Open settings and themes",
                                    visualSize = 38.dp,
                                    iconSize = 18.dp,
                                    modifier = Modifier.testTag("topbar_settings_button"),
                                )
                                LiquidGlassOrbButton(
                                    onClick = { viewModel.refreshAll(forceHistoryRefresh = false, userInitiated = true) },
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_desc),
                                    highlighted = true,
                                    visualSize = 38.dp,
                                    iconSize = 18.dp,
                                    modifier = Modifier.testTag("topbar_refresh_button"),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = tokens.topBarBg,
                            scrolledContainerColor = tokens.topBarBg.copy(alpha = if (tokens.showGlassSpecular) 0.85f else 1f),
                        ),
                    )
                    if (tokens.topBarBorder != Color.Transparent) {
                        androidx.compose.material3.HorizontalDivider(
                            thickness = if (tokens.compactDensity && !tokens.isDark) 2.dp else 0.8.dp,
                            color = tokens.topBarBorder,
                        )
                    }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = if (tokens.showGlassSpecular) {
                                    tokens.navContainerBg.copy(alpha = 0.72f)
                                } else {
                                    tokens.navContainerBg
                                },
                                contentColor = tokens.textPrimary,
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(top = 12.dp),
                                ) {
                                    AppDestination.entries.forEach { dest ->
                                        val selected = currentDestination == dest
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentDestination = dest },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            modifier = Modifier.testTag(dest.tag),
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        ) {
                            when (currentDestination) {
                                AppDestination.LIVE -> LiveHomeScreen(
                                    uiState = uiState,
                                    onRefresh = { viewModel.refreshAll(forceHistoryRefresh = false, userInitiated = true) },
                                    onSelectTimeframe = viewModel::selectTimeframe,
                                    onToggleAutoPoll = viewModel::toggleAutoPoll,
                                    onSelectFeedSource = viewModel::selectPreferredFeed,
                                    onOpenConverter = { currentDestination = AppDestination.CONVERT },
                                    onPickBaseCurrency = { pickerPurpose = PickerPurpose.ACTIVE_BASE },
                                    onPickQuoteCurrency = { pickerPurpose = PickerPurpose.ACTIVE_QUOTE },
                                    onSwapPair = viewModel::swapPair,
                                    onSelectPair = viewModel::selectPair,
                                    onToggleFavorite = { viewModel.toggleFavoritePair() },
                                    onOpenManageWatchlist = { showWatchlistSheet = true },
                                    onSetWatchlistDisplayStyle = viewModel::setWatchlistDisplayStyle,
                                    onOpenAlerts = { showAlertsSheet = true },
                                    onOpenAnalytics = { showAnalyticsSheet = true },
                                    bottomContentPadding = bottomContentPadding,
                                )

                                AppDestination.CONVERT -> ConverterScreen(
                                    uiState = uiState,
                                    onPickBaseCurrency = { pickerPurpose = PickerPurpose.ACTIVE_BASE },
                                    onPickQuoteCurrency = { pickerPurpose = PickerPurpose.ACTIVE_QUOTE },
                                    onSwapPair = viewModel::swapPair,
                                    onUpdateFeePercent = viewModel::updateTransferFee,
                                    onUpdateFixedFee = viewModel::updateFixedTransferFee,
                                    onUpdateBenchmarkMarkup = viewModel::updateBenchmarkMarkup,
                                    onSelectPrecision = viewModel::setDefaultPrecision,
                                    onSaveConversion = viewModel::recordConversion,
                                    onDeleteConversion = viewModel::deleteConversion,
                                    onClearConversions = viewModel::clearConversions,
                                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    bottomContentPadding = bottomContentPadding,
                                )

                                AppDestination.HISTORY -> HistoryScreen(
                                    uiState = uiState,
                                    onSelectAggregation = viewModel::setHistoryAggregation,
                                    onPickBaseCurrency = { pickerPurpose = PickerPurpose.ACTIVE_BASE },
                                    onPickQuoteCurrency = { pickerPurpose = PickerPurpose.ACTIVE_QUOTE },
                                    onForceSyncHistory = { viewModel.refreshAll(forceHistoryRefresh = true, userInitiated = true) },
                                    onBuildCsv = viewModel::buildHistoryCsv,
                                    bottomContentPadding = bottomContentPadding,
                                )
                            }
                        }
                    }

                    if (tokens.showMaterialFab) {
                        val fabIcon = when (currentDestination) {
                            AppDestination.LIVE -> Icons.Rounded.CurrencyExchange
                            AppDestination.CONVERT -> Icons.Rounded.SwapHoriz
                            AppDestination.HISTORY -> Icons.Rounded.Refresh
                        }
                        val fabDesc = when (currentDestination) {
                            AppDestination.LIVE -> "Open currency converter"
                            AppDestination.CONVERT -> "Swap currencies"
                            AppDestination.HISTORY -> "Sync history"
                        }
                        androidx.compose.material3.FloatingActionButton(
                            onClick = {
                                when (currentDestination) {
                                    AppDestination.LIVE -> currentDestination = AppDestination.CONVERT
                                    AppDestination.CONVERT -> viewModel.swapPair()
                                    AppDestination.HISTORY -> viewModel.refreshAll(forceHistoryRefresh = true, userInitiated = true)
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .then(if (useDockedBottomBar) Modifier else Modifier.navigationBarsPadding())
                                .padding(
                                    end = 16.dp,
                                    bottom = when {
                                        useDockedBottomBar -> 16.dp
                                        useNavRail -> 16.dp
                                        else -> 94.dp
                                    },
                                )
                                .testTag("material_you_fab"),
                        ) {
                            Icon(imageVector = fabIcon, contentDescription = fabDesc)
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(if (useDockedBottomBar) Modifier else Modifier.navigationBarsPadding())
                            .padding(
                                bottom = when {
                                    useDockedBottomBar -> 16.dp
                                    useNavRail -> 16.dp
                                    tokens.navIsFloatingDock -> 102.dp
                                    else -> 80.dp
                                },
                                start = 16.dp,
                                end = 16.dp,
                            ),
                    )

                    if (!useNavRail && tokens.navIsFloatingDock) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            tokens.backgroundBottom.copy(alpha = 0.72f),
                                            tokens.backgroundBottom.copy(alpha = 0.94f),
                                        )
                                    )
                                )
                                .padding(top = 28.dp),
                        ) {
                            LiquidGlassFloatingDock(
                                items = navItems,
                                selectedIndex = currentDestination.ordinal,
                                onSelect = { idx -> currentDestination = AppDestination.entries[idx] },
                            )
                        }
                    }
                }
            }

            // Currency Picker Sheet
            pickerPurpose?.let { purpose ->
                val (title, selectedCode, disabledCode) = when (purpose) {
                    PickerPurpose.ACTIVE_BASE -> Triple("Select Base Currency", uiState.selectedPair.baseCode, uiState.selectedPair.quoteCode)
                    PickerPurpose.ACTIVE_QUOTE -> Triple("Select Target Currency", uiState.selectedPair.quoteCode, uiState.selectedPair.baseCode)
                    PickerPurpose.WIDGET_BASE -> Triple("Widget Base Currency", uiState.preferences.widgetPair.baseCode, null)
                    PickerPurpose.WIDGET_QUOTE -> Triple("Widget Target Currency", uiState.preferences.widgetPair.quoteCode, uiState.preferences.widgetPair.baseCode)
                    PickerPurpose.COMP_BASE -> Triple("Compare Pair Base", uiState.comparisonPair.baseCode, null)
                    PickerPurpose.COMP_QUOTE -> Triple("Compare Pair Target", uiState.comparisonPair.quoteCode, uiState.comparisonPair.baseCode)
                    PickerPurpose.WATCHLIST_BASE -> Triple("Watchlist Base Currency", uiState.selectedPair.baseCode, null)
                    PickerPurpose.WATCHLIST_QUOTE -> Triple("Watchlist Target Currency", uiState.selectedPair.quoteCode, pendingWatchlistBase)
                }
                AppModalBottomSheet(
                    onDismissRequest = { pickerPurpose = null },
                ) {
                    CurrencyPickerContent(
                        title = title,
                        selectedCode = selectedCode,
                        disabledCode = disabledCode,
                        onSelect = { currency ->
                            when (purpose) {
                                PickerPurpose.ACTIVE_BASE -> {
                                    viewModel.selectBaseCurrency(currency.code)
                                    pickerPurpose = null
                                }
                                PickerPurpose.ACTIVE_QUOTE -> {
                                    viewModel.selectQuoteCurrency(currency.code)
                                    pickerPurpose = null
                                }
                                PickerPurpose.WIDGET_BASE -> {
                                    val wQuote = if (currency.code == uiState.preferences.widgetPair.quoteCode) {
                                        uiState.preferences.widgetPair.baseCode
                                    } else uiState.preferences.widgetPair.quoteCode
                                    viewModel.updateWidgetPair(CurrencyPair(currency.code, wQuote))
                                    pickerPurpose = PickerPurpose.WIDGET_QUOTE
                                }
                                PickerPurpose.WIDGET_QUOTE -> {
                                    viewModel.updateWidgetPair(CurrencyPair(uiState.preferences.widgetPair.baseCode, currency.code))
                                    pickerPurpose = null
                                }
                                PickerPurpose.COMP_BASE -> {
                                    val cQuote = if (currency.code == uiState.comparisonPair.quoteCode) {
                                        uiState.comparisonPair.baseCode
                                    } else uiState.comparisonPair.quoteCode
                                    viewModel.selectComparisonPair(CurrencyPair(currency.code, cQuote))
                                    pickerPurpose = PickerPurpose.COMP_QUOTE
                                }
                                PickerPurpose.COMP_QUOTE -> {
                                    viewModel.selectComparisonPair(CurrencyPair(uiState.comparisonPair.baseCode, currency.code))
                                    pickerPurpose = null
                                }
                                PickerPurpose.WATCHLIST_BASE -> {
                                    pendingWatchlistBase = currency.code
                                    pickerPurpose = PickerPurpose.WATCHLIST_QUOTE
                                }
                                PickerPurpose.WATCHLIST_QUOTE -> {
                                    val base = pendingWatchlistBase ?: uiState.selectedPair.baseCode
                                    if (base != currency.code) {
                                        val newPair = CurrencyPair(base, currency.code)
                                        viewModel.addFavoritePair(newPair)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Added ${newPair.slashLabel} to watchlist")
                                        }
                                    }
                                    pendingWatchlistBase = null
                                    pickerPurpose = null
                                }
                            }
                        },
                    )
                }
            }

            if (showThemeSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showThemeSheet = false },
                ) {
                    ThemeStudioContent(
                        selectedFamily = uiState.preferences.themeFamily,
                        selectedLiquidPreset = uiState.preferences.appTheme,
                        appearanceMode = uiState.preferences.appearanceMode,
                        systemIsDark = systemIsDark,
                        onSelectFamily = { family ->
                            viewModel.updateThemeFamily(family, syncWidget = true, systemIsDark = systemIsDark)
                            scope.launch {
                                snackbarHostState.showSnackbar("${family.label} applied to app & widgets")
                            }
                        },
                        onSelectLiquidPreset = { preset ->
                            viewModel.updateAppTheme(preset, syncWidget = true)
                            scope.launch {
                                snackbarHostState.showSnackbar("Liquid Glass · ${preset.label} applied")
                            }
                        },
                        onSelectAppearanceMode = { mode ->
                            viewModel.updateAppearanceMode(mode, systemIsDark = systemIsDark)
                            scope.launch {
                                snackbarHostState.showSnackbar("Appearance mode: ${mode.label}")
                            }
                        },
                    )
                }
            }

            if (showAlertsSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showAlertsSheet = false },
                ) {
                    AlertsManagerSheetContent(
                        uiState = uiState,
                        onAddAlert = viewModel::addAlert,
                        onToggleAlert = viewModel::toggleAlert,
                        onDeleteAlert = viewModel::deleteAlert,
                    )
                }
            }

            if (showAnalyticsSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showAnalyticsSheet = false },
                ) {
                    AdvancedAnalyticsSheetContent(
                        uiState = uiState,
                        onPickComparisonPair = { pickerPurpose = PickerPurpose.COMP_BASE },
                    )
                }
            }

            if (showSettingsSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showSettingsSheet = false },
                ) {
                    SettingsSheetContent(
                        uiState = uiState,
                        onOpenThemeStudio = {
                            showSettingsSheet = false
                            showThemeSheet = true
                        },
                        onSelectLocale = viewModel::setPreferredLocale,
                        onSelectPrecision = viewModel::setDefaultPrecision,
                        onSelectRefreshSeconds = viewModel::setRefreshIntervalSeconds,
                        onSelectFeedSource = viewModel::selectPreferredFeed,
                        onPickDefaultBase = { pickerPurpose = PickerPurpose.ACTIVE_BASE },
                        onPickDefaultQuote = { pickerPurpose = PickerPurpose.ACTIVE_QUOTE },
                        onSaveProviderCredential = viewModel::saveProviderCredential,
                        onClearProviderCredential = viewModel::clearProviderCredential,
                    )
                }
            }

            if (showWidgetSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showWidgetSheet = false },
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(max = 650.dp)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 24.dp),
                    ) {
                        WidgetStudioCard(
                            uiState = uiState,
                            selectedStyle = uiState.preferences.widgetStyle,
                            onSelectStyle = { style ->
                                viewModel.updateWidgetStyle(style)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Widget style set to ${style.label}")
                                }
                            },
                            onSelectWidgetPair = { pickerPurpose = PickerPurpose.WIDGET_BASE },
                            onSelectRefreshMinutes = viewModel::updateWidgetRefreshMinutes,
                            onUpdateDisplayPrefs = viewModel::updateWidgetDisplayPrefs,
                            onPinWidget = { sizeOption ->
                                showWidgetSheet = false
                                handlePinWidget(sizeOption)
                            },
                        )
                    }
                }
            }

            if (showWatchlistSheet) {
                AppModalBottomSheet(
                    onDismissRequest = { showWatchlistSheet = false },
                ) {
                    com.example.ui.components.WatchlistManagerSheetContent(
                        uiState = uiState,
                        onSelectPair = { pair ->
                            viewModel.selectPair(pair)
                            showWatchlistSheet = false
                        },
                        onOpenAddPair = {
                            pendingWatchlistBase = null
                            pickerPurpose = PickerPurpose.WATCHLIST_BASE
                        },
                        onRemovePair = viewModel::removeFavoritePair,
                        onMovePair = viewModel::moveFavoritePair,
                        onMovePairToTop = viewModel::moveFavoritePairToTop,
                        onSetDisplayStyle = viewModel::setWatchlistDisplayStyle,
                        onResetDefaultOrder = {
                            viewModel.setFavoritePairOrder(com.example.domain.CurrencyCatalog.DEFAULT_FAVORITES)
                            scope.launch {
                                snackbarHostState.showSnackbar("Watchlist reset to default order")
                            }
                        },
                        onSaveDefaultAndClose = {
                            showWatchlistSheet = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Preferred watchlist order saved")
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppModalBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val tokens = LocalThemeTokens.current
    val glass = LocalLiquidGlass.current
    val useGlassGradient = tokens.renderMode == com.example.ui.theme.SurfaceRenderMode.GLASS ||
        tokens.renderMode == com.example.ui.theme.SurfaceRenderMode.MATERIAL_TONAL ||
        tokens.renderMode == com.example.ui.theme.SurfaceRenderMode.GRADIENT_SOLID

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (useGlassGradient) Color.Transparent else tokens.sheetContainerBg,
        contentColor = tokens.textPrimary,
        dragHandle = null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(
                    if (useGlassGradient) {
                        Brush.verticalGradient(
                            colors = listOf(
                                glass.backdropMid,
                                glass.backdropTop,
                                glass.backdropBottom,
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(tokens.sheetContainerBg, tokens.sheetContainerBg))
                    }
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                content()
            }
            // Subtle floating pill drag handle overlaid cleanly with no opaque black bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(tokens.textSecondary.copy(alpha = 0.45f)),
            )
        }
    }
}

