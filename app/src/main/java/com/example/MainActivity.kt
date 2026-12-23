package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LovoraRepository
import com.example.data.p2p.LovoraNotifier
import com.example.data.p2p.SoundAndHaptics
import com.example.ui.LovoraTab
import com.example.ui.LovoraViewModel
import com.example.ui.components.AnimatedToastBanner
import com.example.ui.screens.DatesScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfilePairingScreen
import com.example.ui.screens.QuestionsInboxScreen
import com.example.ui.theme.LovoraTheme

class MainActivity : ComponentActivity() {

    private var pendingTab by mutableStateOf<LovoraTab?>(null)
    private var pendingDeepLink by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIntent(intent)
        setContent {
            LovoraTheme {
                val viewModel: LovoraViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val repository = LovoraRepository(app.applicationContext)
                            LovoraViewModel(
                                repository = repository,
                                onTriggerHaptic = { SoundAndHaptics.triggerSoftPulse(app.applicationContext) }
                            )
                        }
                    }
                )

                LaunchedEffect(pendingTab, pendingDeepLink) {
                    if (pendingTab != null) {
                        viewModel.selectTab(pendingTab!!)
                    }
                    if (pendingDeepLink != null) {
                        viewModel.handleIncomingDeepLink(pendingDeepLink)
                    }
                    if (pendingTab != null || pendingDeepLink != null) {
                        pendingTab = null
                        pendingDeepLink = null
                    }
                }

                LovoraApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIntent(intent)
    }

    private fun captureIntent(intent: Intent?) {
        intent?.getStringExtra(LovoraNotifier.EXTRA_TARGET_TAB)?.let { target ->
            pendingTab = when (target) {
                "inbox" -> LovoraTab.INBOX
                "games" -> LovoraTab.GAMES
                "dates" -> LovoraTab.DATES
                "profile" -> LovoraTab.PROFILE
                else -> LovoraTab.HOME
            }
        }
        intent?.data?.let { data ->
            pendingDeepLink = data
        }
    }
}

private data class NavMeta(
    val tab: LovoraTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NavItems = listOf(
    NavMeta(LovoraTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavMeta(LovoraTab.INBOX, Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_inbox"),
    NavMeta(LovoraTab.GAMES, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    NavMeta(LovoraTab.DATES, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_dates"),
    NavMeta(LovoraTab.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun LovoraApp(viewModel: LovoraViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val couple by viewModel.coupleState.collectAsStateWithLifecycle()
    val peerState by viewModel.peerState.collectAsStateWithLifecycle()
    val tunnelState by viewModel.tunnelState.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val pings by viewModel.recentPings.collectAsStateWithLifecycle()
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val dailyAnswers by viewModel.dailyAnswers.collectAsStateWithLifecycle()
    val inboxThreads by viewModel.inboxThreads.collectAsStateWithLifecycle()
    val inboxReplies by viewModel.inboxReplies.collectAsStateWithLifecycle()
    val latestDrawing by viewModel.latestDrawing.collectAsStateWithLifecycle()
    val dateIdeas by viewModel.dateIdeas.collectAsStateWithLifecycle()
    val ttt by viewModel.tttState.collectAsStateWithLifecycle()
    val c4 by viewModel.c4State.collectAsStateWithLifecycle()
    val dg by viewModel.dgState.collectAsStateWithLifecycle()
    val tod by viewModel.todState.collectAsStateWithLifecycle()
    val rp by viewModel.rpState.collectAsStateWithLifecycle()
    val dice by viewModel.diceState.collectAsStateWithLifecycle()
    val roulette by viewModel.rouletteState.collectAsStateWithLifecycle()
    val activeToast by viewModel.activeToast.collectAsStateWithLifecycle()
    val thumbMatchPulse by viewModel.thumbMatchPulse.collectAsStateWithLifecycle()
    val selectedDeckQuestions by viewModel.selectedDeckQuestions.collectAsStateWithLifecycle()

    if (selectedTab != LovoraTab.HOME) {
        BackHandler { viewModel.selectTab(LovoraTab.HOME) }
    }

    val warmBg = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            MaterialTheme.colorScheme.background
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(warmBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        NavItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(1f))
                        NavItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val state = couple
                    if (state == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Crossfade(targetState = selectedTab, label = "lovora_tab_switch") { tab ->
                            when (tab) {
                                LovoraTab.HOME -> HomeScreen(
                                    couple = state,
                                    peerState = peerState,
                                    todos = todos,
                                    recentPings = pings,
                                    latestDrawing = latestDrawing,
                                    thumbMatchPulse = thumbMatchPulse,
                                    decodeStrokes = viewModel::decodeStrokes,
                                    onOpenPair = { viewModel.selectTab(LovoraTab.PROFILE) },
                                    onRestoreStreak = viewModel::restoreMissedStreak,
                                    onPickPhotoUri = viewModel::setSharedPhotoUri,
                                    onSetPhotoUrl = viewModel::setSharedPhotoUrl,
                                    onSendPing = viewModel::sendPing,
                                    onThumbHoldChanged = viewModel::setThumbHold,
                                    onSendThinkingOfYou = viewModel::sendThinkingOfYou,
                                    onSendDrawing = viewModel::sendDrawing,
                                    onAddTodo = viewModel::addTodo,
                                    onToggleTodo = viewModel::toggleTodo,
                                    onDeleteTodo = viewModel::deleteTodo,
                                    onOpenDailyQuestion = { viewModel.selectTab(LovoraTab.INBOX) }
                                )

                                LovoraTab.INBOX -> QuestionsInboxScreen(
                                    couple = state,
                                    decks = decks,
                                    dailyAnswers = dailyAnswers,
                                    inboxThreads = inboxThreads,
                                    inboxReplies = inboxReplies,
                                    selectedDeckQuestions = selectedDeckQuestions,
                                    onLoadDeckQuestions = viewModel::loadDeckQuestions,
                                    onUnlockPremium = viewModel::unlockPremiumDecks,
                                    onSubmitAnswer = viewModel::submitAnswer,
                                    onSendReply = viewModel::sendInboxReply
                                )

                                LovoraTab.GAMES -> GamesScreen(
                                    couple = state,
                                    ttt = ttt,
                                    c4 = c4,
                                    dg = dg,
                                    tod = tod,
                                    rp = rp,
                                    dice = dice,
                                    roulette = roulette,
                                    onSendInvite = viewModel::sendGameInvite,
                                    onClearInvite = viewModel::clearGameInvite,
                                    onPlayTtt = viewModel::playTicTacToe,
                                    onResetTtt = viewModel::resetTicTacToe,
                                    onPlayC4 = viewModel::playConnectFour,
                                    onResetC4 = viewModel::resetConnectFour,
                                    onUpdateDgStrokes = viewModel::updateDrawGuessStrokes,
                                    onSubmitDgGuess = viewModel::submitDrawGuess,
                                    onNextDgRound = viewModel::nextDrawGuessRound,
                                    onSetTodHeat = viewModel::setTodHeatLevel,
                                    onDrawTod = viewModel::drawTodCard,
                                    onCompleteTod = viewModel::completeTodCard,
                                    onAddCustomTod = viewModel::addCustomTodPrompt,
                                    onSetRpCategory = viewModel::setRoleplayCategory,
                                    onSelectRpScenario = viewModel::loadRoleplayScenario,
                                    onSwapRpRoles = viewModel::swapRoleplayRoles,
                                    onDealRpTwist = viewModel::dealRoleplayTwist,
                                    onSendRpMessage = viewModel::sendRoleplayMessage,
                                    onSetDiceHeat = viewModel::setDiceHeatLevel,
                                    onRollDice = viewModel::rollDesireDice,
                                    onSetRouletteHeat = viewModel::setRouletteHeatLevel,
                                    onSpinRoulette = viewModel::spinLoveRoulette,
                                    onCompleteRoulette = viewModel::completeRouletteChallenge
                                )

                                LovoraTab.DATES -> DatesScreen(
                                    ideas = dateIdeas,
                                    onToggleSaveBucket = viewModel::toggleSaveToBucket,
                                    onUpdateBucketItem = viewModel::updateBucketItem
                                )

                                LovoraTab.PROFILE -> ProfilePairingScreen(
                                    couple = state,
                                    peerState = peerState,
                                    tunnelState = tunnelState,
                                    onHostSession = viewModel::hostSession,
                                    onStartPublicTunnel = viewModel::startPublicTunnel,
                                    onStopPublicTunnel = viewModel::stopPublicTunnel,
                                    onJoinPeer = viewModel::joinPeer,
                                    onStartDiscovery = viewModel::startDiscovery,
                                    onDisconnect = viewModel::disconnectPeer,
                                    onRegenerateCode = viewModel::regeneratePairingCode,
                                    onRefreshIp = viewModel::refreshLocalIp,
                                    onUpdateMyProfile = viewModel::updateMyProfile,
                                    onUpdatePartnerName = viewModel::updatePartnerName,
                                    onUnlockPremium = viewModel::unlockPremiumDecks
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedToastBanner(
            toast = activeToast,
            onDismiss = viewModel::dismissToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )
    }
}
