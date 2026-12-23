package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LovoraRepository
import com.example.data.ToastEvent
import com.example.data.games.ConnectFourState
import com.example.data.games.DesireDiceState
import com.example.data.games.DrawGuessState
import com.example.data.games.RoleplayState
import com.example.data.games.RouletteState
import com.example.data.games.TicTacToeState
import com.example.data.games.TruthOrDareState
import com.example.data.local.CoupleStateEntity
import com.example.data.local.DailyAnswerEntity
import com.example.data.local.DateIdeaEntity
import com.example.data.local.DrawingSnapshotEntity
import com.example.data.local.GameStateEntity
import com.example.data.local.InboxReplyEntity
import com.example.data.local.InboxThreadEntity
import com.example.data.local.PingEventEntity
import com.example.data.local.QuestionDeckEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.TodoItemEntity
import com.example.data.p2p.DrawStroke
import com.example.data.p2p.PeerConnectionState
import com.example.data.p2p.SoundAndHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LovoraTab(val label: String) {
    HOME("Home"),
    INBOX("Inbox"),
    GAMES("Games"),
    DATES("Dates"),
    PROFILE("Profile")
}

class LovoraViewModel(
    val repository: LovoraRepository,
    private val onTriggerHaptic: () -> Unit = {}
) : ViewModel() {

    val peerState: StateFlow<PeerConnectionState> = repository.peerState
    val tunnelState: StateFlow<com.example.data.p2p.TunnelState> = repository.tunnelState
    val coupleState: StateFlow<CoupleStateEntity?> = repository.coupleState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val todos: StateFlow<List<TodoItemEntity>> = repository.todos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentPings: StateFlow<List<PingEventEntity>> = repository.recentPings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val decks: StateFlow<List<QuestionDeckEntity>> = repository.decks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dailyAnswers: StateFlow<List<DailyAnswerEntity>> = repository.dailyAnswers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val inboxThreads: StateFlow<List<InboxThreadEntity>> = repository.inboxThreads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val inboxReplies: StateFlow<List<InboxReplyEntity>> = repository.inboxReplies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val latestDrawing: StateFlow<DrawingSnapshotEntity?> = repository.latestDrawing
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val dateIdeas: StateFlow<List<DateIdeaEntity>> = repository.dateIdeas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tttState: StateFlow<TicTacToeState> = repository.gameStates
        .map { list -> repository.decodeTtt(list.firstOrNull { it.id == "TTT" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TicTacToeState())

    val c4State: StateFlow<ConnectFourState> = repository.gameStates
        .map { list -> repository.decodeC4(list.firstOrNull { it.id == "C4" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConnectFourState())

    val dgState: StateFlow<DrawGuessState> = repository.gameStates
        .map { list -> repository.decodeDg(list.firstOrNull { it.id == "DG" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DrawGuessState())

    val todState: StateFlow<TruthOrDareState> = repository.gameStates
        .map { list -> repository.decodeTod(list.firstOrNull { it.id == "TOD" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TruthOrDareState())

    val rpState: StateFlow<RoleplayState> = repository.gameStates
        .map { list -> repository.decodeRp(list.firstOrNull { it.id == "RP" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoleplayState())

    val diceState: StateFlow<DesireDiceState> = repository.gameStates
        .map { list -> repository.decodeDice(list.firstOrNull { it.id == "DICE" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DesireDiceState())

    val rouletteState: StateFlow<RouletteState> = repository.gameStates
        .map { list -> repository.decodeRoulette(list.firstOrNull { it.id == "ROULETTE" }?.stateJson) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RouletteState())

    val gameEntities: StateFlow<List<GameStateEntity>> = repository.gameStates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(LovoraTab.HOME)
    val selectedTab: StateFlow<LovoraTab> = _selectedTab.asStateFlow()

    private val _activeToast = MutableStateFlow<ToastEvent?>(null)
    val activeToast: StateFlow<ToastEvent?> = _activeToast.asStateFlow()

    private val _thumbMatchPulse = MutableStateFlow(false)
    val thumbMatchPulse: StateFlow<Boolean> = _thumbMatchPulse.asStateFlow()

    private val _selectedDeckQuestions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val selectedDeckQuestions: StateFlow<List<QuestionEntity>> = _selectedDeckQuestions.asStateFlow()

    init {
        viewModelScope.launch {
            repository.toasts.collect { toast ->
                _activeToast.value = toast
                delay(3200)
                if (_activeToast.value?.id == toast.id) {
                    _activeToast.value = null
                }
            }
        }
        viewModelScope.launch {
            repository.simultaneousTouch.collect {
                _thumbMatchPulse.value = true
                onTriggerHaptic()
                SoundAndHaptics.playWarmChime()
                delay(2400)
                _thumbMatchPulse.value = false
            }
        }
    }

    fun selectTab(tab: LovoraTab) {
        _selectedTab.value = tab
    }

    fun dismissToast() {
        _activeToast.value = null
    }

    // Pairing & Profile
    fun hostSession() = viewModelScope.launch { repository.hostSession() }
    fun joinPeer(ip: String, port: Int, code: String) = viewModelScope.launch {
        repository.joinPeerSession(ip, port, code)
    }
    fun startDiscovery() = repository.startDiscovery()
    fun stopDiscovery() = repository.stopDiscovery()
    fun disconnectPeer() = repository.disconnectPeer()
    fun startPublicTunnel() = viewModelScope.launch { repository.startPublicTunnel() }
    fun stopPublicTunnel() = repository.stopPublicTunnel()
    fun regeneratePairingCode() = viewModelScope.launch { repository.regeneratePairingCode() }
    fun refreshLocalIp(): String = repository.p2p.refreshLocalIp()

    fun handleIncomingDeepLink(uri: Uri?) {
        if (uri == null) return
        val code = uri.getQueryParameter("code").orEmpty().trim().uppercase()
        val myTunnelHost = tunnelState.value.publicUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .lowercase()
        val isSelfHost = (myTunnelHost.isNotBlank() && uri.toString().lowercase().contains(myTunnelHost)) ||
            (peerState.value.mode == com.example.data.p2p.PeerMode.HOSTING &&
                !uri.host.isNullOrBlank() &&
                uri.host.equals(peerState.value.localIp, ignoreCase = true))
        if (isSelfHost) {
            _selectedTab.value = LovoraTab.PROFILE
            return
        }
        when {
            uri.scheme == "lovora" && uri.host == "pair" -> {
                if (code.length == 6) {
                    val hostParam = uri.getQueryParameter("host").orEmpty()
                    if (hostParam.isNotBlank()) {
                        if (com.example.data.p2p.P2pSyncEngine.isTunnelOrWebUrl(hostParam)) {
                            joinPeer(hostParam, 443, code)
                        } else if (hostParam.contains(":")) {
                            val parts = hostParam.split(":")
                            val ip = parts.getOrNull(0).orEmpty()
                            val port = parts.getOrNull(1)?.toIntOrNull() ?: 45821
                            if (ip.isNotBlank()) joinPeer(ip, port, code)
                        }
                    }
                    _selectedTab.value = LovoraTab.PROFILE
                }
            }
            (uri.scheme == "https" || uri.scheme == "http") && code.length == 6 -> {
                if (!uri.host.isNullOrBlank()) {
                    val fullHost = if (uri.port > 0) "${uri.host}:${uri.port}" else uri.host!!
                    val baseUrl = "${uri.scheme}://$fullHost"
                    if (com.example.data.p2p.P2pSyncEngine.isTunnelOrWebUrl(baseUrl) || uri.port == 45822 || uri.port == 45821) {
                        joinPeer(baseUrl, if (uri.port > 0) uri.port else 443, code)
                    }
                }
                _selectedTab.value = LovoraTab.PROFILE
            }
        }
    }

    fun updateMyProfile(name: String, status: String) = viewModelScope.launch {
        repository.updateMyProfile(name, status)
    }

    fun updatePartnerName(name: String) = viewModelScope.launch {
        repository.updatePartnerDisplayName(name)
    }

    fun updateStartDate(epochDay: Long) = viewModelScope.launch {
        repository.updateStartDate(epochDay)
    }

    fun restoreMissedStreak() = viewModelScope.launch { repository.restoreMissedStreak() }
    fun unlockPremiumDecks() = viewModelScope.launch { repository.unlockPremiumDecks() }

    fun setSharedPhotoUrl(url: String) = viewModelScope.launch {
        repository.setSharedPhotoFromUrl(url)
    }

    fun setSharedPhotoUri(uri: Uri) = viewModelScope.launch {
        repository.setSharedPhotoFromUri(uri)
    }

    // Todos
    fun addTodo(title: String) = viewModelScope.launch { repository.addTodo(title) }
    fun toggleTodo(item: TodoItemEntity) = viewModelScope.launch { repository.toggleTodo(item) }
    fun deleteTodo(item: TodoItemEntity) = viewModelScope.launch { repository.deleteTodo(item) }

    // Affection Pings & Thumb Touch
    fun sendPing(type: String) = viewModelScope.launch { repository.sendPing(type) }
    fun setThumbHold(isHolding: Boolean) = viewModelScope.launch { repository.setThumbHold(isHolding) }
    fun sendThinkingOfYou() = viewModelScope.launch { repository.sendThinkingOfYouCard() }

    // Questions & Inbox
    fun loadDeckQuestions(deckId: String) = viewModelScope.launch {
        _selectedDeckQuestions.value = repository.loadQuestionsForDeck(deckId)
    }

    fun submitAnswer(
        answerId: String,
        question: QuestionEntity,
        deckTitle: String,
        answer: String,
        dateKey: String = LovoraRepository.epochDayToDateKey(LovoraRepository.currentEpochDay())
    ) = viewModelScope.launch {
        repository.submitAnswer(answerId, question, deckTitle, answer, dateKey)
    }

    fun sendInboxReply(threadId: String, body: String) = viewModelScope.launch {
        repository.sendInboxReply(threadId, body)
    }

    // Drawings
    fun sendDrawing(strokes: List<DrawStroke>, caption: String = "") = viewModelScope.launch {
        repository.sendDrawing(strokes, caption)
    }
    fun decodeStrokes(json: String?): List<DrawStroke> = repository.decodeStrokes(json)

    // Dates
    fun toggleSaveToBucket(idea: DateIdeaEntity) = viewModelScope.launch {
        repository.toggleSaveToBucketList(idea)
    }
    fun updateBucketItem(idea: DateIdeaEntity, status: String, targetDate: String) = viewModelScope.launch {
        repository.updateBucketItem(idea, status, targetDate)
    }

    // Games
    fun sendGameInvite(gameName: String) = viewModelScope.launch { repository.sendGameInvite(gameName) }
    fun clearGameInvite() = viewModelScope.launch { repository.clearGameInvite() }
    fun playTicTacToe(index: Int) = viewModelScope.launch { repository.playTicTacToe(index) }
    fun resetTicTacToe() = viewModelScope.launch { repository.resetTicTacToe() }
    fun playConnectFour(col: Int) = viewModelScope.launch { repository.playConnectFour(col) }
    fun resetConnectFour() = viewModelScope.launch { repository.resetConnectFour() }
    fun updateDrawGuessStrokes(strokes: List<DrawStroke>) = viewModelScope.launch {
        repository.updateDrawGuessStrokes(strokes)
    }
    fun submitDrawGuess(text: String) = viewModelScope.launch { repository.submitDrawGuess(text) }
    fun nextDrawGuessRound(packKey: String = "COZY") = viewModelScope.launch { repository.nextDrawGuessRound(packKey) }

    // Truth or Dare
    fun setTodHeatLevel(level: String) = viewModelScope.launch { repository.setTodHeatLevel(level) }
    fun drawTodCard(type: String) = viewModelScope.launch { repository.drawTodCard(type) }
    fun completeTodCard(status: String) = viewModelScope.launch { repository.completeTodCard(status) }
    fun addCustomTodPrompt(type: String, prompt: String) = viewModelScope.launch { repository.addCustomTodPrompt(type, prompt) }

    // Roleplays
    fun setRoleplayCategory(category: String) = viewModelScope.launch { repository.setRoleplayCategory(category) }
    fun loadRoleplayScenario(id: String) = viewModelScope.launch { repository.loadRoleplayScenario(id) }
    fun swapRoleplayRoles() = viewModelScope.launch { repository.swapRoleplayRoles() }
    fun dealRoleplayTwist() = viewModelScope.launch { repository.dealRoleplayTwist() }
    fun sendRoleplayMessage(text: String) = viewModelScope.launch { repository.sendRoleplayMessage(text) }

    // Desire Dice
    fun setDiceHeatLevel(level: String) = viewModelScope.launch { repository.setDiceHeatLevel(level) }
    fun rollDesireDice() = viewModelScope.launch { repository.rollDesireDice() }

    // Love Roulette
    fun setRouletteHeatLevel(level: String) = viewModelScope.launch { repository.setRouletteHeatLevel(level) }
    fun spinLoveRoulette() = viewModelScope.launch { repository.spinLoveRoulette() }
    fun completeRouletteChallenge() = viewModelScope.launch { repository.completeRouletteChallenge() }

    override fun onCleared() {
        super.onCleared()
        repository.release()
    }
}
