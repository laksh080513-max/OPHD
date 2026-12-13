package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.getMarketStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.TradingViewModel
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

fun handleGoogleSignIn(
    context: android.content.Context,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val credentialManager = CredentialManager.create(context)
    val webClientId = "YOUR_WEB_CLIENT_ID_HERE.apps.googleusercontent.com"

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            credentialManager.getCredential(
                request = request,
                context = context
            )
            onSuccess()
        } catch (e: GetCredentialException) {
            onError("Google Sign In failed. Please configure your Web Client ID.")
        } catch (e: Exception) {
            onError("Error: ${e.message}")
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgMidnight
                ) {
                    TradeAppMainScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TradeAppMainScreen(
    viewModel: TradingViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Observe StateFlows
    val watchlist by viewModel.watchlist.collectAsState()
    val selectedSymbol by viewModel.selectedSymbol.collectAsState()
    val selectedTimeframe by viewModel.selectedTimeframe.collectAsState()
    val candles by viewModel.candles.collectAsState()
    val isCandlesLoading by viewModel.isCandlesLoading.collectAsState()
    val candlesError by viewModel.candlesError.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val showSMA by viewModel.showSMA.collectAsState()
    val showEMA by viewModel.showEMA.collectAsState()
    val showRSI by viewModel.showRSI.collectAsState()
    val showUTBot by viewModel.showUTBot.collectAsState()
    val smaPeriod by viewModel.smaPeriod.collectAsState()
    val emaPeriod by viewModel.emaPeriod.collectAsState()
    val rsiPeriod by viewModel.rsiPeriod.collectAsState()
    val utBotSensitivity by viewModel.utBotSensitivity.collectAsState()
    val portfolioSummary by viewModel.portfolioSummary.collectAsState()
    val positions by viewModel.positions.collectAsState()
    val orderHistory by viewModel.orderHistory.collectAsState()
    val livePrices by viewModel.livePrices.collectAsState()
    val priceChanges by viewModel.priceChanges.collectAsState()
    val priceChangePercents by viewModel.priceChangePercents.collectAsState()
    val newsList by viewModel.news.collectAsState()

    // Quick Stock Menu State
    var growwStockSymbol by remember { mutableStateOf<String?>(null) }
    var growwStockName by remember { mutableStateOf("") }

    // Chart Workspace Dialog States
    var showPineEditor by remember { mutableStateOf(false) }
    var aiFilterSelected by remember { mutableStateOf(false) }
    var isChartFullscreen by remember { mutableStateOf(false) }

    val isIndianMarketOpen = remember {
        try {
            getMarketStatus("NSE:RELIANCE").isOpen
        } catch (e: Exception) {
            false
        }
    }

    var backStack by remember {
        mutableStateOf(if (isIndianMarketOpen) listOf("EXPLORE", "CHART") else listOf("EXPLORE"))
    }
    val currentScreen = backStack.last()

    val navigateTo: (String) -> Unit = { screen ->
        if (backStack.last() != screen) {
            isChartFullscreen = false
            val newStack = backStack.toMutableList()
            newStack.remove(screen)
            newStack.add(screen)
            backStack = newStack
        }
    }

    val navigateBack: () -> Unit = {
        if (isChartFullscreen) {
            isChartFullscreen = false
        } else if (backStack.size > 1) {
            backStack = backStack.dropLast(1)
        }
    }

    var isBooting by remember { mutableStateOf(true) }
    var isLoggedIn by remember { mutableStateOf(false) }
    var showSignInDialog by remember { mutableStateOf(false) }
    var showProDialog by remember { mutableStateOf(false) }
    var proDialogFeatureName by remember { mutableStateOf("") }

    var showEmailForm by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = backStack.size > 1 || isChartFullscreen) {
        navigateBack()
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1400)
        isBooting = false
    }

    LaunchedEffect(Unit) {
        viewModel.notification.collectLatest { msg ->
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    if (isBooting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgMidnight),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(40.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.max_view_logo),
                        contentDescription = "Max View Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Max View",
                        color = TextWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Native Real-Time Charting & Paper Terminal",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    CircularProgressIndicator(
                        color = AccentOrange,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "DESIGNED & DEVELOPED BY",
                        color = TextMuted,
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "lakshophd",
                        color = AccentOrange,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
        return
    }

    val primaryTabs = setOf("EXPLORE", "WATCHLIST", "CHART", "PAPER_TRADING")
    val isPrimaryTab = currentScreen in primaryTabs
    val screenTitle = when (currentScreen) {
        "EXPLORE" -> "Explore"
        "WATCHLIST" -> "Markets"
        "CHART" -> "Chart"
        "PAPER_TRADING" -> "Portfolio"
        "HOME" -> "Market News"
        "AI_ANALYTICS" -> "AI Intelligence"
        "SEARCH" -> "Search Markets"
        else -> "Settings"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentScreen != "CHART",
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceDark,
                drawerContentColor = TextWhite
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Branded Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.max_view_logo),
                                contentDescription = "Max View Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column {
                                Text(
                                    text = "Max View",
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = if (isProUserEnabled.value) "PRO TIER ACTIVE" else "STANDARD PLAN",
                                    color = if (isProUserEnabled.value) AccentOrange else TextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = BorderNavy, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(4.dp))

                        NavigationDrawerItem(
                            label = { Text("Market News", fontWeight = FontWeight.SemiBold) },
                            selected = currentScreen == "HOME",
                            onClick = {
                                navigateTo("HOME")
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Newspaper, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = SurfaceCard,
                                selectedIconColor = AccentOrange,
                                selectedTextColor = AccentOrange,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextWhite
                            )
                        )

                        NavigationDrawerItem(
                            label = { Text("AI Stock Intelligence", fontWeight = FontWeight.SemiBold) },
                            selected = currentScreen == "AI_ANALYTICS",
                            onClick = {
                                navigateTo("AI_ANALYTICS")
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = SurfaceCard,
                                selectedIconColor = AccentOrange,
                                selectedTextColor = AccentOrange,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextWhite
                            )
                        )

                        NavigationDrawerItem(
                            label = { Text("Settings & Preferences", fontWeight = FontWeight.SemiBold) },
                            selected = currentScreen == "SETTINGS",
                            onClick = {
                                navigateTo("SETTINGS")
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = SurfaceCard,
                                selectedIconColor = AccentOrange,
                                selectedTextColor = AccentOrange,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextWhite
                            )
                        )

                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = if (isLoggedIn) "Sign Out" else "Sign In",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            selected = false,
                            onClick = {
                                if (isLoggedIn) {
                                    isLoggedIn = false
                                } else {
                                    showSignInDialog = true
                                }
                                scope.launch { drawerState.close() }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isLoggedIn) Icons.AutoMirrored.Filled.ExitToApp else Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = if (isLoggedIn) BearRed else TextMuted
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = if (isLoggedIn) BearRed else TextWhite
                            )
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(color = BorderNavy, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Built by", color = TextMuted, fontSize = 11.sp)
                        Text(
                            text = "lakshophd",
                            color = AccentOrange,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isChartFullscreen) {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = screenTitle,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            },
                            navigationIcon = {
                                if (isPrimaryTab) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("menu_drawer_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Open Menu",
                                            tint = TextWhite
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { navigateBack() },
                                        modifier = Modifier.testTag("top_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = TextWhite
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = BgMidnight
                            ),
                            actions = {
                                IconButton(
                                    onClick = {
                                        if (currentScreen == "AI_ANALYTICS") {
                                            navigateBack()
                                        } else {
                                            navigateTo("AI_ANALYTICS")
                                        }
                                    },
                                    modifier = Modifier.testTag("ai_analytics_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "AI Intelligence",
                                        tint = if (currentScreen == "AI_ANALYTICS") AccentOrange else TextWhite
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (currentScreen == "SEARCH") {
                                            navigateBack()
                                        } else {
                                            navigateTo("SEARCH")
                                        }
                                    },
                                    modifier = Modifier.testTag("search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search Markets",
                                        tint = if (currentScreen == "SEARCH") AccentOrange else TextWhite
                                    )
                                }
                            }
                        )
                        HorizontalDivider(color = BorderNavy, thickness = 1.dp)
                    }
                }
            },
            bottomBar = {
                if (!isChartFullscreen) {
                    Column {
                        HorizontalDivider(color = BorderNavy, thickness = 1.dp)
                        NavigationBar(
                            containerColor = SurfaceDark,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == "EXPLORE",
                                onClick = { navigateTo("EXPLORE") },
                                icon = { Icon(Icons.Default.Explore, contentDescription = "Explore") },
                                label = { Text("Explore", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentOrange,
                                    selectedTextColor = AccentOrange,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = SurfaceCard
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == "WATCHLIST",
                                onClick = { navigateTo("WATCHLIST") },
                                icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Markets") },
                                label = { Text("Markets", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentOrange,
                                    selectedTextColor = AccentOrange,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = SurfaceCard
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == "CHART",
                                onClick = { navigateTo("CHART") },
                                icon = { Icon(Icons.Default.ShowChart, contentDescription = "Chart") },
                                label = { Text("Chart", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentOrange,
                                    selectedTextColor = AccentOrange,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = SurfaceCard
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == "PAPER_TRADING",
                                onClick = { navigateTo("PAPER_TRADING") },
                                icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Portfolio") },
                                label = { Text("Portfolio", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentOrange,
                                    selectedTextColor = AccentOrange,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = SurfaceCard
                                )
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(BgMidnight)
            ) {
                when (currentScreen) {
                    "HOME" -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Recent Market News",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = TextWhite
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val isProActive = isProUserEnabled.value
                                            Surface(
                                                color = if (isProActive) AccentOrange.copy(alpha = 0.16f) else SurfaceCard,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = if (isProActive) "PRO TIER" else "STANDARD PLAN",
                                                    color = if (isProActive) AccentOrange else TextMuted,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text("• Live Market Briefs", color = TextMuted, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            items(newsList) { news ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.selectSymbol(news.symbol)
                                            navigateTo("CHART")
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("${news.source} · ${news.time}", color = TextMuted, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(news.title, color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = BullGreen.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = news.symbol,
                                                color = BullGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "WATCHLIST" -> {
                        NativeMarketsScreener(
                            watchlistItems = watchlist,
                            isSyncing = isSyncing,
                            onRefresh = { viewModel.refreshPrices() },
                            onStockClick = { sym, name ->
                                growwStockSymbol = sym
                                growwStockName = name
                                viewModel.selectSymbol(sym)
                            },
                            onAnalyzeChart = { sym ->
                                growwStockSymbol = null
                                viewModel.selectSymbol(sym)
                                navigateTo("CHART")
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    "CHART" -> {
                        ChartWorkspace(
                            selectedSymbol = selectedSymbol,
                            selectedTimeframe = selectedTimeframe,
                            candles = candles,
                            isCandlesLoading = isCandlesLoading,
                            candlesError = candlesError,
                            watchlist = watchlist,
                            positions = positions,
                            portfolioSummary = portfolioSummary,
                            livePrices = livePrices,
                            priceChanges = priceChanges,
                            priceChangePercents = priceChangePercents,
                            showSMA = showSMA,
                            showEMA = showEMA,
                            showRSI = showRSI,
                            showUTBot = showUTBot,
                            smaPeriod = smaPeriod,
                            emaPeriod = emaPeriod,
                            rsiPeriod = rsiPeriod,
                            utBotSensitivity = utBotSensitivity,
                            aiFilterSelected = aiFilterSelected,
                            isChartFullscreen = isChartFullscreen,
                            onToggleFullscreen = { isChartFullscreen = !isChartFullscreen },
                            onSelectTimeframe = { tf -> viewModel.selectTimeframe(tf) },
                            onShowProRequired = { featureName ->
                                proDialogFeatureName = featureName
                                showProDialog = true
                            },
                            onToggleWatchlist = { isInWatchlist ->
                                if (isInWatchlist) {
                                    viewModel.deleteTicker(selectedSymbol)
                                } else {
                                    viewModel.addSymbolToWatchlist(selectedSymbol)
                                }
                            },
                            onToggleSMA = { viewModel.toggleSMA() },
                            onToggleEMA = { viewModel.toggleEMA() },
                            onToggleRSI = { viewModel.toggleRSI() },
                            onToggleUTBot = { viewModel.toggleUTBot() },
                            onUpdateSmaPeriod = { viewModel.updateSmaPeriod(it) },
                            onUpdateEmaPeriod = { viewModel.updateEmaPeriod(it) },
                            onUpdateRsiPeriod = { viewModel.updateRsiPeriod(it) },
                            onUpdateUtBotSensitivity = { viewModel.updateUtBotSensitivity(it) },
                            onToggleAiFilter = { aiFilterSelected = !aiFilterSelected },
                            onOpenPineEditor = { showPineEditor = true },
                            onRetryCandles = { viewModel.retryLoadCandles() },
                            onLoadMoreCandles = { viewModel.loadOlderCandles() },
                            onExecuteOrder = { type, shares, optionType ->
                                viewModel.executePaperTrade(type, shares, optionType)
                            },
                            onSaveStopLossTakeProfit = { sym, sl, tp ->
                                viewModel.setStopLossAndTakeProfit(sym, sl, tp)
                            },
                            onClosePosition = { sym, qty ->
                                viewModel.executeSellDirect(sym, qty)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    "PAPER_TRADING" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            MyPortfolioSection(
                                summary = portfolioSummary,
                                positions = positions,
                                orderHistory = orderHistory,
                                onSellFull = { symbol, qty -> viewModel.executeSellDirect(symbol, qty) },
                                selectedSymbol = selectedSymbol,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }

                    "EXPLORE" -> {
                        ExploreSection(
                            watchlistItems = watchlist,
                            livePrices = livePrices,
                            priceChanges = priceChanges,
                            priceChangePercents = priceChangePercents,
                            selectedSymbol = selectedSymbol,
                            onSymbolSelect = { sym ->
                                growwStockSymbol = null
                                viewModel.selectSymbol(sym)
                            },
                            onNavigateToChart = {
                                growwStockSymbol = null
                                navigateTo("CHART")
                            },
                            onStockClick = { sym, name ->
                                growwStockSymbol = sym
                                growwStockName = name
                            },
                            onRefresh = { viewModel.refreshPrices() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    "AI_ANALYTICS" -> {
                        var selectedSubTab by remember { mutableStateOf("AI") }
                        Column(modifier = Modifier.fillMaxSize()) {
                            TabRow(
                                selectedTabIndex = if (selectedSubTab == "AI") 0 else 1,
                                containerColor = BgMidnight,
                                contentColor = TextWhite,
                                indicator = { tabPositions ->
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[if (selectedSubTab == "AI") 0 else 1]),
                                        color = AccentOrange
                                    )
                                }
                            ) {
                                Tab(
                                    selected = selectedSubTab == "AI",
                                    onClick = { selectedSubTab = "AI" },
                                    text = { Text("AI Assistant") },
                                    selectedContentColor = AccentOrange,
                                    unselectedContentColor = TextMuted
                                )
                                Tab(
                                    selected = selectedSubTab == "ANALYTICS",
                                    onClick = { selectedSubTab = "ANALYTICS" },
                                    text = { Text("Analytics") },
                                    selectedContentColor = AccentOrange,
                                    unselectedContentColor = TextMuted
                                )
                            }
                            if (selectedSubTab == "AI") {
                                AiAssistantSection(
                                    onSymbolSelect = { sym -> viewModel.selectSymbol(sym) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                AnalyticsSection(
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    "SEARCH" -> {
                        SearchScreen(
                            watchlistItems = watchlist,
                            livePrices = livePrices,
                            priceChangePercents = priceChangePercents,
                            onStockSelected = { sym, name ->
                                growwStockSymbol = sym
                                growwStockName = name
                                viewModel.selectSymbol(sym)
                                navigateTo("CHART")
                            },
                            onToggleWatchlist = { sym, name, cat ->
                                val isFav = watchlist.any { it.item.symbol.equals(sym, ignoreCase = true) }
                                if (isFav) {
                                    viewModel.removeSymbolFromWatchlist(sym)
                                } else {
                                    viewModel.addSymbolToWatchlist(sym, name, cat)
                                }
                            },
                            onBack = { navigateBack() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    else -> {
                        SettingsSection(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    if (showPineEditor) {
        PineEditorDialog(
            onDismiss = { showPineEditor = false },
            onApply = { showPineEditor = false }
        )
    }

    if (showSignInDialog) {
        AlertDialog(
            onDismissRequest = {
                showSignInDialog = false
                showEmailForm = false
            },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = if (showEmailForm) "Sign In with Email" else "Sign In",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (showEmailForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email", color = TextMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = BorderNavy,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password", color = TextMuted) },
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = BorderNavy,
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { showEmailForm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentOrange,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Sign in with Email", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                handleGoogleSignIn(
                                    context = context,
                                    scope = scope,
                                    onSuccess = {
                                        isLoggedIn = true
                                        showSignInDialog = false
                                    },
                                    onError = { error ->
                                        scope.launch { snackbarHostState.showSnackbar(error) }
                                        showSignInDialog = false
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextWhite,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                if (showEmailForm) {
                    Button(
                        onClick = {
                            isLoggedIn = true
                            showSignInDialog = false
                            showEmailForm = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentOrange,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Login", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (showEmailForm) showEmailForm = false else showSignInDialog = false
                    }
                ) {
                    Text(if (showEmailForm) "Back" else "Cancel", color = TextMuted)
                }
            }
        )
    }

    if (showProDialog) {
        AlertDialog(
            onDismissRequest = { showProDialog = false },
            containerColor = SurfaceDark,
            icon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Premium",
                    tint = AccentOrange,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "Unlock Max View Pro",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$proDialogFeatureName is included in Max View Pro.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(color = BorderNavy)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Fast Sub-Minute Candles", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Study price action on 5s, 15s, and 30s intervals.", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Gemini Stock Intelligence", color = TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Full technical and fundamental AI reports.", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isProUserEnabled.value = true
                        showProDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Text("Unlock Free Trial", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProDialog = false }) {
                    Text("Maybe Later", color = TextMuted)
                }
            }
        )
    }

    if (growwStockSymbol != null) {
        val sym = growwStockSymbol!!
        val itemWithPrice = watchlist.find { it.item.symbol.equals(sym, ignoreCase = true) }
        val price = livePrices[sym] ?: itemWithPrice?.price ?: viewModel.repository.ensureLivePrice(sym)
        val chgAmount = priceChanges[sym] ?: itemWithPrice?.changeAmount ?: 0.0
        val chgPercent = priceChangePercents[sym] ?: itemWithPrice?.changePercent ?: 0.0
        val name = growwStockName.ifBlank { itemWithPrice?.item?.name ?: sym }

        GrowwStockMenu(
            symbol = sym,
            name = name,
            currentPrice = price,
            changeAmount = chgAmount,
            changePercent = chgPercent,
            repository = viewModel.repository,
            onWidenClick = {
                viewModel.selectSymbol(sym)
                growwStockSymbol = null
                navigateTo("CHART")
            },
            onDismiss = { growwStockSymbol = null },
            onBuyClick = {
                viewModel.selectSymbol(sym)
                growwStockSymbol = null
                navigateTo("CHART")
            },
            onSellClick = {
                viewModel.selectSymbol(sym)
                growwStockSymbol = null
                navigateTo("CHART")
            },
            onSelectOtherStock = { newSym, newName ->
                growwStockSymbol = newSym
                growwStockName = newName
                viewModel.selectSymbol(newSym)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PineEditorDialog(onDismiss: () -> Unit, onApply: (String) -> Unit) {
    var code by remember { mutableStateOf("//@version=5\nindicator(\"My Script\")\nplot(close)\n") }
    var selectedVersion by remember { mutableStateOf("v5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pine Script Editor", color = TextWhite, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedVersion == "v5",
                        onClick = {
                            selectedVersion = "v5"
                            code = "//@version=5\nindicator(\"My Script v5\")\nplot(close)\n"
                        },
                        label = { Text("v5") }
                    )
                    FilterChip(
                        selected = selectedVersion == "v6",
                        onClick = {
                            selectedVersion = "v6"
                            code = "//@version=6\nindicator(\"My Script v6\")\nplot(close)\n"
                        },
                        label = { Text("v6") }
                    )
                }
            }
        },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = TextWhite
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BgMidnight,
                    unfocusedContainerColor = BgMidnight,
                    focusedBorderColor = AccentOrange,
                    unfocusedBorderColor = BorderNavy
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onApply(code) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentOrange,
                    contentColor = Color.Black
                )
            ) {
                Text("Apply to Chart", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = SurfaceDark,
        textContentColor = TextWhite,
        titleContentColor = TextWhite
    )
}
