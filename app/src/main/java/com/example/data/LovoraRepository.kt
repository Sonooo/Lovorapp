package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.games.ConnectFourState
import com.example.data.games.CoupleGameDecks
import com.example.data.games.CustomTodPrompt
import com.example.data.games.DesireDiceState
import com.example.data.games.DrawGuessMessage
import com.example.data.games.DrawGuessState
import com.example.data.games.GameLogic
import com.example.data.games.RoleplayMessage
import com.example.data.games.RoleplayState
import com.example.data.games.RouletteState
import com.example.data.games.TicTacToeState
import com.example.data.games.TodHistoryItem
import com.example.data.games.TruthOrDareState
import com.example.data.local.AppDatabase
import com.example.data.local.CoupleStateEntity
import com.example.data.local.DailyAnswerEntity
import com.example.data.local.DateIdeaEntity
import com.example.data.local.DrawingSnapshotEntity
import com.example.data.local.GameStateEntity
import com.example.data.local.InboxReplyEntity
import com.example.data.local.InboxThreadEntity
import com.example.data.local.LovoraDao
import com.example.data.local.PingEventEntity
import com.example.data.local.QuestionDeckEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.SeedData
import com.example.data.local.TodoItemEntity
import com.example.data.p2p.CoupleMetaPayload
import com.example.data.p2p.DailyAnswerPayload
import com.example.data.p2p.DateIdeaPayload
import com.example.data.p2p.DrawStroke
import com.example.data.p2p.DrawingPayload
import com.example.data.p2p.FullSyncPayload
import com.example.data.p2p.GameStatePayload
import com.example.data.p2p.HelloPayload
import com.example.data.p2p.InboxReplyPayload
import com.example.data.p2p.InboxThreadPayload
import com.example.data.p2p.LovoraNotifier
import com.example.data.p2p.P2pEnvelope
import com.example.data.p2p.P2pSyncEngine
import com.example.data.p2p.P2pTypes
import com.example.data.p2p.PeerConnectionState
import com.example.data.p2p.PingPayload
import com.example.data.p2p.ThumbHoldPayload
import com.example.data.p2p.TodoPayload
import com.squareup.moshi.Types
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

data class ToastEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val kind: String = "INFO" // "PING", "MATCH", "STREAK", "INFO", "ERROR"
)

class LovoraRepository(
    private val context: Context
) {

    private val db = AppDatabase.getInstance(context)
    private val dao: LovoraDao = db.lovoraDao()
    val p2p = P2pSyncEngine(context)
    private val moshi = p2p.moshi
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Moshi Adapters
    private val helloAdapter = moshi.adapter(HelloPayload::class.java)
    private val metaAdapter = moshi.adapter(CoupleMetaPayload::class.java)
    private val todoAdapter = moshi.adapter(TodoPayload::class.java)
    private val pingAdapter = moshi.adapter(PingPayload::class.java)
    private val holdAdapter = moshi.adapter(ThumbHoldPayload::class.java)
    private val answerAdapter = moshi.adapter(DailyAnswerPayload::class.java)
    private val threadAdapter = moshi.adapter(InboxThreadPayload::class.java)
    private val replyAdapter = moshi.adapter(InboxReplyPayload::class.java)
    private val drawingAdapter = moshi.adapter(DrawingPayload::class.java)
    private val dateAdapter = moshi.adapter(DateIdeaPayload::class.java)
    private val gameAdapter = moshi.adapter(GameStatePayload::class.java)
    private val fullSyncAdapter = moshi.adapter(FullSyncPayload::class.java)
    private val strokeListAdapter = moshi.adapter<List<DrawStroke>>(
        Types.newParameterizedType(List::class.java, DrawStroke::class.java)
    )
    private val tttAdapter = moshi.adapter(TicTacToeState::class.java)
    private val c4Adapter = moshi.adapter(ConnectFourState::class.java)
    private val dgAdapter = moshi.adapter(DrawGuessState::class.java)
    private val todAdapter = moshi.adapter(TruthOrDareState::class.java)
    private val rpAdapter = moshi.adapter(RoleplayState::class.java)
    private val diceAdapter = moshi.adapter(DesireDiceState::class.java)
    private val rouletteAdapter = moshi.adapter(RouletteState::class.java)

    val peerState: StateFlow<PeerConnectionState> = p2p.state
    val tunnelState: StateFlow<com.example.data.p2p.TunnelState> = p2p.tunnelState
    val coupleState: Flow<CoupleStateEntity> = dao.observeCoupleState().filterNotNull()
    val todos: Flow<List<TodoItemEntity>> = dao.observeTodos()
    val recentPings: Flow<List<PingEventEntity>> = dao.observeRecentPings()
    val decks: Flow<List<QuestionDeckEntity>> = dao.observeDecks()
    val dailyAnswers: Flow<List<DailyAnswerEntity>> = dao.observeDailyAnswers()
    val inboxThreads: Flow<List<InboxThreadEntity>> = dao.observeInboxThreads()
    val inboxReplies: Flow<List<InboxReplyEntity>> = dao.observeAllReplies()
    val latestDrawing: Flow<DrawingSnapshotEntity?> = dao.observeLatestDrawing()
    val dateIdeas: Flow<List<DateIdeaEntity>> = dao.observeDateIdeas()
    val gameStates: Flow<List<GameStateEntity>> = dao.observeGameStates()

    private val _toasts = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 16)
    val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

    private val _simultaneousTouch = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val simultaneousTouch: SharedFlow<Unit> = _simultaneousTouch.asSharedFlow()

    init {
        scope.launch {
            initializeIfNeeded()
            listenIncomingP2p()
        }
    }

    private suspend fun initializeIfNeeded() {
        val today = currentEpochDay()
        if (dao.getDeckCount() == 0) {
            dao.upsertDecks(SeedData.decks)
            dao.upsertQuestions(SeedData.questions)
        }
        if (dao.getDateIdeaCount() == 0) {
            dao.upsertDateIdeas(SeedData.dateIdeas)
        }

        var state = dao.getCoupleState()
        if (state == null) {
            val deviceId = "dev_${UUID.randomUUID().toString().take(8)}"
            val code = generatePairingCode()
            val coupleId = "cpl_${code.lowercase()}"
            state = CoupleStateEntity(
                id = CoupleStateEntity.SINGLETON_ID,
                coupleId = coupleId,
                pairingCode = code,
                myDeviceId = deviceId,
                myName = "You",
                partnerName = "Partner",
                startDateEpochDay = today - 120L, // editable start date
                streakCount = 0,
                missedStreakCount = 0,
                lastStreakDateEpochDay = 0L,
                gemBalance = 20, // starter welcome + daily 10
                lastDailyGemDateEpochDay = today,
                isPremium = false,
                myStatusText = "Here & ready to connect",
                partnerStatusText = "Pair devices to sync live"
            )
            dao.upsertCoupleState(state)
        } else {
            // Daily +10 free gems check & missed streak check
            var updated = state
            if (updated.lastDailyGemDateEpochDay < today) {
                updated = updated.copy(
                    gemBalance = updated.gemBalance + 10,
                    lastDailyGemDateEpochDay = today,
                    updatedAt = System.currentTimeMillis()
                )
                _toasts.emit(ToastEvent(title = "Daily +10 Gems", subtitle = "Your free daily gems arrived", kind = "INFO"))
            }
            if (updated.streakCount > 0 && updated.lastStreakDateEpochDay > 0L &&
                (today - updated.lastStreakDateEpochDay) > 1L
            ) {
                updated = updated.copy(
                    missedStreakCount = updated.streakCount,
                    streakCount = 0,
                    updatedAt = System.currentTimeMillis()
                )
            }
            if (updated != state) {
                dao.upsertCoupleState(updated)
                state = updated
            }
        }

        // Ensure today's daily question exists
        ensureDailyQuestionExists(today)

        // Ensure initial game states exist
        if (dao.getGameState("TTT") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "TTT",
                    stateJson = tttAdapter.toJson(TicTacToeState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("C4") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "C4",
                    stateJson = c4Adapter.toJson(ConnectFourState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("DG") == null) {
            val (word, hint) = GameLogic.drawPrompts.first()
            dao.upsertGameState(
                GameStateEntity(
                    id = "DG",
                    stateJson = dgAdapter.toJson(DrawGuessState(word = word, hint = hint)),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("TOD") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "TOD",
                    stateJson = todAdapter.toJson(TruthOrDareState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("RP") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "RP",
                    stateJson = rpAdapter.toJson(RoleplayState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("DICE") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "DICE",
                    stateJson = diceAdapter.toJson(DesireDiceState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }
        if (dao.getGameState("ROULETTE") == null) {
            dao.upsertGameState(
                GameStateEntity(
                    id = "ROULETTE",
                    stateJson = rouletteAdapter.toJson(RouletteState()),
                    currentTurnDeviceId = state.myDeviceId
                )
            )
        }

        // Configure P2P identity
        refreshP2pIdentity(state)
    }

    private suspend fun ensureDailyQuestionExists(todayEpochDay: Long) {
        val dateKey = epochDayToDateKey(todayEpochDay)
        val existing = dao.getDailyAnswerById("daily_$dateKey")
        if (existing != null) return
        val allFreeQuestions = dao.getAllQuestions().filter {
            it.deckId in listOf("never_have_i_ever", "green_or_red_flag", "agree_or_disagree", "spill_the_tea")
        }
        if (allFreeQuestions.isEmpty()) return
        val picked = allFreeQuestions[abs(todayEpochDay.toInt()) % allFreeQuestions.size]
        val deckTitle = SeedData.decks.firstOrNull { it.id == picked.deckId }?.title ?: "Daily Question"
        dao.upsertDailyAnswer(
            DailyAnswerEntity(
                id = "daily_$dateKey",
                questionId = picked.id,
                deckId = picked.deckId,
                deckTitle = deckTitle,
                prompt = picked.prompt,
                format = picked.format,
                optionA = picked.optionA,
                optionB = picked.optionB,
                dateKey = dateKey
            )
        )
    }

    private fun refreshP2pIdentity(state: CoupleStateEntity) {
        p2p.configureIdentity(
            deviceId = state.myDeviceId,
            name = state.myName,
            pairingCode = state.pairingCode
        ) {
            helloAdapter.toJson(
                HelloPayload(
                    coupleId = state.coupleId,
                    startDateEpochDay = state.startDateEpochDay,
                    statusText = state.myStatusText,
                    isPremium = state.isPremium
                )
            )
        }
    }

    private fun listenIncomingP2p() {
        scope.launch {
            p2p.incoming.collect { envelope ->
                handleIncomingEnvelope(envelope)
            }
        }
    }

    private suspend fun handleIncomingEnvelope(envelope: P2pEnvelope) {
        val current = dao.getCoupleState() ?: return
        when (envelope.type) {
            P2pTypes.HELLO, P2pTypes.HELLO_ACK -> {
                val hello = runCatching { helloAdapter.fromJson(envelope.payloadJson) }.getOrNull()
                val updated = current.copy(
                    isPaired = true,
                    partnerDeviceId = envelope.senderDeviceId,
                    partnerName = envelope.senderName.ifBlank { current.partnerName },
                    partnerStatusText = hello?.statusText?.ifBlank { "Online now" } ?: "Online now",
                    isPremium = current.isPremium || (hello?.isPremium == true),
                    startDateEpochDay = if (hello != null && hello.startDateEpochDay > 0L) {
                        minOf(current.startDateEpochDay, hello.startDateEpochDay)
                    } else current.startDateEpochDay,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertCoupleState(updated)
                refreshP2pIdentity(updated)
                _toasts.emit(
                    ToastEvent(
                        title = "Paired with ${updated.partnerName}",
                        subtitle = "Direct peer-to-peer sync is active",
                        kind = "MATCH"
                    )
                )
                // Push full state snapshot so both devices reconcile offline edits
                sendFullSyncSnapshot()
            }

            P2pTypes.COUPLE_META -> {
                val meta = runCatching { metaAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val updated = current.copy(
                    startDateEpochDay = meta.startDateEpochDay ?: current.startDateEpochDay,
                    partnerStatusText = meta.statusText ?: current.partnerStatusText,
                    partnerName = meta.partnerName ?: envelope.senderName.ifBlank { current.partnerName },
                    streakCount = meta.streakCount?.let { maxOf(current.streakCount, it) } ?: current.streakCount,
                    lastStreakDateEpochDay = meta.lastStreakDateEpochDay ?: current.lastStreakDateEpochDay,
                    isPremium = current.isPremium || (meta.isPremium == true),
                    sharedPhotoBase64 = meta.sharedPhotoBase64 ?: current.sharedPhotoBase64,
                    sharedPhotoUrl = meta.sharedPhotoUrl ?: current.sharedPhotoUrl,
                    activeGameInvite = meta.activeGameInvite ?: current.activeGameInvite,
                    winsTttPartner = meta.winsTtt ?: current.winsTttPartner,
                    winsC4Partner = meta.winsC4 ?: current.winsC4Partner,
                    winsDgPartner = meta.winsDg ?: current.winsDgPartner,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertCoupleState(updated)
                if (!meta.activeGameInvite.isNullOrBlank()) {
                    _toasts.emit(
                        ToastEvent(
                            title = "Game Invite!",
                            subtitle = "${updated.partnerName} invited you to ${meta.activeGameInvite}",
                            kind = "PING"
                        )
                    )
                    LovoraNotifier.notifyEvent(
                        context,
                        title = "Game Invite!",
                        body = "${updated.partnerName} invited you to play ${meta.activeGameInvite}",
                        targetTab = "games"
                    )
                }
            }

            P2pTypes.TODO_UPSERT -> {
                val payload = runCatching { todoAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val existing = dao.getAllTodosRaw().firstOrNull { it.id == payload.id }
                if (existing == null || payload.updatedAt >= existing.updatedAt) {
                    dao.upsertTodo(
                        TodoItemEntity(
                            id = payload.id,
                            title = payload.title,
                            isCompleted = payload.isCompleted,
                            createdBy = payload.createdBy,
                            updatedAt = payload.updatedAt,
                            isDeleted = payload.isDeleted
                        )
                    )
                }
            }

            P2pTypes.PING -> {
                val payload = runCatching { pingAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                dao.insertPing(
                    PingEventEntity(
                        id = payload.id,
                        type = payload.type,
                        fromDeviceId = payload.fromDeviceId,
                        fromName = payload.fromName,
                        createdAt = payload.createdAt
                    )
                )
                val label = when (payload.type) {
                    "HUG" -> "sent you a warm hug"
                    "KISS" -> "sent you a kiss"
                    else -> "sent you a playful wink"
                }
                _toasts.emit(
                    ToastEvent(
                        title = "${payload.fromName} $label!",
                        subtitle = "Just now over P2P",
                        kind = "PING"
                    )
                )
                LovoraNotifier.notifyEvent(
                    context,
                    title = "${payload.fromName} $label!",
                    body = "Open Lovora to send one back",
                    targetTab = "home"
                )
            }

            P2pTypes.THUMB_HOLD -> {
                val payload = runCatching { holdAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val updated = current.copy(partnerHoldTimestamp = payload.holdTimestamp)
                dao.upsertCoupleState(updated)
                val now = System.currentTimeMillis()
                if (payload.holdTimestamp > 0L && updated.myHoldTimestamp > 0L &&
                    abs(now - updated.myHoldTimestamp) < 10_000L
                ) {
                    _simultaneousTouch.emit(Unit)
                }
            }

            P2pTypes.DAILY_ANSWER -> {
                val payload = runCatching { answerAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val existing = dao.getDailyAnswerById(payload.id)
                val myAns = existing?.myAnswer.orEmpty()
                val bothAnswered = myAns.isNotBlank() && payload.senderAnswer.isNotBlank()
                val merged = DailyAnswerEntity(
                    id = payload.id,
                    questionId = payload.questionId,
                    deckId = payload.deckId,
                    deckTitle = payload.deckTitle,
                    prompt = payload.prompt,
                    format = payload.format,
                    optionA = payload.optionA,
                    optionB = payload.optionB,
                    dateKey = payload.dateKey,
                    myAnswer = myAns,
                    partnerAnswer = payload.senderAnswer,
                    myAnsweredAt = existing?.myAnsweredAt ?: 0L,
                    partnerAnsweredAt = payload.senderAnsweredAt,
                    isRevealed = bothAnswered,
                    updatedAt = maxOf(existing?.updatedAt ?: 0L, payload.updatedAt)
                )
                dao.upsertDailyAnswer(merged)

                if (bothAnswered && existing?.isRevealed != true) {
                    onQuestionRevealed(merged)
                } else if (!bothAnswered) {
                    _toasts.emit(
                        ToastEvent(
                            title = "${envelope.senderName} answered!",
                            subtitle = "Submit your answer to unlock both",
                            kind = "INFO"
                        )
                    )
                }
            }

            P2pTypes.INBOX_THREAD -> {
                val payload = runCatching { threadAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                dao.upsertInboxThread(
                    InboxThreadEntity(
                        id = payload.id,
                        type = payload.type,
                        title = payload.title,
                        prompt = payload.prompt,
                        myAnswer = payload.receiverAnswer,
                        partnerAnswer = payload.senderAnswer,
                        createdAt = payload.createdAt,
                        updatedAt = payload.updatedAt
                    )
                )
                if (payload.type == "THINKING_OF_YOU") {
                    _toasts.emit(
                        ToastEvent(
                            title = "Thinking of you",
                            subtitle = "${envelope.senderName} held the thumb touch card",
                            kind = "PING"
                        )
                    )
                    LovoraNotifier.notifyEvent(
                        context,
                        title = "Thinking of you",
                        body = "${envelope.senderName} held the Thumb Touch card for you",
                        targetTab = "inbox"
                    )
                }
            }

            P2pTypes.INBOX_REPLY -> {
                val payload = runCatching { replyAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                dao.upsertReply(
                    InboxReplyEntity(
                        id = payload.id,
                        threadId = payload.threadId,
                        senderDeviceId = payload.senderDeviceId,
                        senderName = payload.senderName,
                        body = payload.body,
                        createdAt = payload.createdAt
                    )
                )
                _toasts.emit(
                    ToastEvent(
                        title = "Reply from ${payload.senderName}",
                        subtitle = payload.body.take(80),
                        kind = "PING"
                    )
                )
                LovoraNotifier.notifyEvent(
                    context,
                    title = "Message from ${payload.senderName}",
                    body = payload.body.take(120),
                    targetTab = "inbox"
                )
            }

            P2pTypes.DRAWING -> {
                val payload = runCatching { drawingAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                dao.upsertDrawing(
                    DrawingSnapshotEntity(
                        id = payload.id,
                        strokesJson = payload.strokesJson,
                        senderDeviceId = payload.senderDeviceId,
                        senderName = payload.senderName,
                        caption = payload.caption,
                        updatedAt = payload.updatedAt
                    )
                )
                _toasts.emit(
                    ToastEvent(
                        title = "New doodle from ${payload.senderName}",
                        subtitle = "Updated live on your Home Board",
                        kind = "PING"
                    )
                )
                LovoraNotifier.notifyEvent(
                    context,
                    title = "New doodle from ${payload.senderName}",
                    body = payload.caption.ifBlank { "Updated live on your Home Board" },
                    targetTab = "home"
                )
            }

            P2pTypes.DATE_IDEA_UPDATE -> {
                val payload = runCatching { dateAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val existing = dao.getDateIdeaById(payload.id) ?: return
                if (payload.updatedAt >= existing.updatedAt) {
                    dao.upsertDateIdea(
                        existing.copy(
                            isSavedToBucket = payload.isSavedToBucket,
                            bucketStatus = payload.bucketStatus,
                            targetDate = payload.targetDate,
                            updatedAt = payload.updatedAt
                        )
                    )
                }
            }

            P2pTypes.GAME_STATE -> {
                val payload = runCatching { gameAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                val existing = dao.getGameState(payload.id)
                if (existing == null || payload.updatedAt >= existing.updatedAt) {
                    dao.upsertGameState(
                        GameStateEntity(
                            id = payload.id,
                            stateJson = payload.stateJson,
                            currentTurnDeviceId = payload.currentTurnDeviceId,
                            winnerLabel = payload.winnerLabel,
                            isActive = payload.isActive,
                            updatedAt = payload.updatedAt
                        )
                    )
                }
            }

            P2pTypes.FULL_SYNC -> {
                val snap = runCatching { fullSyncAdapter.fromJson(envelope.payloadJson) }.getOrNull() ?: return
                mergeFullSnapshot(snap, envelope.senderName)
            }
        }
    }

    private suspend fun mergeFullSnapshot(snap: FullSyncPayload, senderName: String) {
        val current = dao.getCoupleState() ?: return
        dao.upsertCoupleState(
            current.copy(
                partnerName = senderName.ifBlank { current.partnerName },
                partnerStatusText = snap.meta.statusText ?: current.partnerStatusText,
                startDateEpochDay = snap.meta.startDateEpochDay?.let { minOf(current.startDateEpochDay, it) }
                    ?: current.startDateEpochDay,
                streakCount = maxOf(current.streakCount, snap.meta.streakCount ?: 0),
                isPremium = current.isPremium || (snap.meta.isPremium == true),
                sharedPhotoBase64 = current.sharedPhotoBase64.ifBlank { snap.meta.sharedPhotoBase64.orEmpty() },
                sharedPhotoUrl = current.sharedPhotoUrl.ifBlank { snap.meta.sharedPhotoUrl.orEmpty() },
                winsTttPartner = maxOf(current.winsTttPartner, snap.meta.winsTtt ?: 0),
                winsC4Partner = maxOf(current.winsC4Partner, snap.meta.winsC4 ?: 0),
                winsDgPartner = maxOf(current.winsDgPartner, snap.meta.winsDg ?: 0)
            )
        )
        val localTodos = dao.getAllTodosRaw().associateBy { it.id }
        val todosToSave = snap.todos.filter { remote ->
            val local = localTodos[remote.id]
            local == null || remote.updatedAt > local.updatedAt
        }.map {
            TodoItemEntity(it.id, it.title, it.isCompleted, it.createdBy, it.updatedAt, it.isDeleted)
        }
        if (todosToSave.isNotEmpty()) dao.upsertTodos(todosToSave)

        snap.dailyAnswers.forEach { remote ->
            val local = dao.getDailyAnswerById(remote.id)
            val myAns = local?.myAnswer.orEmpty()
            val partnerAns = remote.senderAnswer.ifBlank { local?.partnerAnswer.orEmpty() }
            val revealed = myAns.isNotBlank() && partnerAns.isNotBlank()
            dao.upsertDailyAnswer(
                DailyAnswerEntity(
                    id = remote.id,
                    questionId = remote.questionId,
                    deckId = remote.deckId,
                    deckTitle = remote.deckTitle,
                    prompt = remote.prompt,
                    format = remote.format,
                    optionA = remote.optionA,
                    optionB = remote.optionB,
                    dateKey = remote.dateKey,
                    myAnswer = myAns,
                    partnerAnswer = partnerAns,
                    myAnsweredAt = local?.myAnsweredAt ?: 0L,
                    partnerAnsweredAt = maxOf(local?.partnerAnsweredAt ?: 0L, remote.senderAnsweredAt),
                    isRevealed = revealed,
                    updatedAt = maxOf(local?.updatedAt ?: 0L, remote.updatedAt)
                )
            )
        }

        snap.threads.forEach { t ->
            dao.upsertInboxThread(
                InboxThreadEntity(
                    id = t.id,
                    type = t.type,
                    title = t.title,
                    prompt = t.prompt,
                    myAnswer = t.receiverAnswer,
                    partnerAnswer = t.senderAnswer,
                    createdAt = t.createdAt,
                    updatedAt = t.updatedAt
                )
            )
        }
        dao.upsertReplies(snap.replies.map {
            InboxReplyEntity(it.id, it.threadId, it.senderDeviceId, it.senderName, it.body, it.createdAt)
        })
        snap.latestDrawing?.let { d ->
            val local = dao.getLatestDrawing()
            if (local == null || d.updatedAt > local.updatedAt) {
                dao.upsertDrawing(DrawingSnapshotEntity(d.id, d.strokesJson, d.senderDeviceId, d.senderName, d.caption, d.updatedAt))
            }
        }
        val localDates = dao.getAllDateIdeas().associateBy { it.id }
        val datesToSave = snap.dateIdeas.mapNotNull { remote ->
            val local = localDates[remote.id] ?: return@mapNotNull null
            if (remote.updatedAt > local.updatedAt) {
                local.copy(
                    isSavedToBucket = remote.isSavedToBucket,
                    bucketStatus = remote.bucketStatus,
                    targetDate = remote.targetDate,
                    updatedAt = remote.updatedAt
                )
            } else null
        }
        if (datesToSave.isNotEmpty()) dao.upsertDateIdeas(datesToSave)

        val localGames = dao.getAllGameStates().associateBy { it.id }
        val gamesToSave = snap.games.filter { g ->
            val local = localGames[g.id]
            local == null || g.updatedAt > local.updatedAt
        }.map { GameStateEntity(it.id, it.stateJson, it.currentTurnDeviceId, it.winnerLabel, it.isActive, it.updatedAt) }
        if (gamesToSave.isNotEmpty()) dao.upsertGameStates(gamesToSave)
    }

    private suspend fun sendFullSyncSnapshot() {
        val state = dao.getCoupleState() ?: return
        val snapshot = FullSyncPayload(
            meta = CoupleMetaPayload(
                startDateEpochDay = state.startDateEpochDay,
                statusText = state.myStatusText,
                partnerName = state.myName,
                streakCount = state.streakCount,
                lastStreakDateEpochDay = state.lastStreakDateEpochDay,
                isPremium = state.isPremium,
                sharedPhotoBase64 = state.sharedPhotoBase64.takeIf { it.isNotBlank() },
                sharedPhotoUrl = state.sharedPhotoUrl.takeIf { it.isNotBlank() },
                winsTtt = state.winsTttMe,
                winsC4 = state.winsC4Me,
                winsDg = state.winsDgMe
            ),
            todos = dao.getAllTodosRaw().map {
                TodoPayload(it.id, it.title, it.isCompleted, it.createdBy, it.updatedAt, it.isDeleted)
            },
            dailyAnswers = dao.getAllDailyAnswers().filter { it.myAnswer.isNotBlank() }.map {
                DailyAnswerPayload(
                    it.id, it.questionId, it.deckId, it.deckTitle, it.prompt,
                    it.format, it.optionA, it.optionB, it.dateKey,
                    it.myAnswer, it.myAnsweredAt, it.updatedAt
                )
            },
            threads = dao.getAllInboxThreads().map {
                InboxThreadPayload(it.id, it.type, it.title, it.prompt, it.myAnswer, it.partnerAnswer, it.createdAt, it.updatedAt)
            },
            replies = dao.getAllReplies().map {
                InboxReplyPayload(it.id, it.threadId, it.senderDeviceId, it.senderName, it.body, it.createdAt)
            },
            latestDrawing = dao.getLatestDrawing()?.let {
                DrawingPayload(it.id, it.strokesJson, it.senderDeviceId, it.senderName, it.caption, it.updatedAt)
            },
            dateIdeas = dao.getAllDateIdeas().filter { it.updatedAt > 0L && it.isSavedToBucket }.map {
                DateIdeaPayload(it.id, it.isSavedToBucket, it.bucketStatus, it.targetDate, it.updatedAt)
            },
            games = dao.getAllGameStates().map {
                GameStatePayload(it.id, it.stateJson, it.currentTurnDeviceId, it.winnerLabel, it.isActive, it.updatedAt)
            }
        )
        p2p.sendEnvelope(P2pTypes.FULL_SYNC, fullSyncAdapter.toJson(snapshot))
    }

    // ---------- Pairing & Profile ----------

    fun release() {
        p2p.release()
    }

    suspend fun regeneratePairingCode(): String {
        val code = generatePairingCode()
        val state = dao.getCoupleState() ?: return code
        val updated = state.copy(
            pairingCode = code,
            coupleId = "cpl_${code.lowercase()}",
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updated)
        refreshP2pIdentity(updated)
        return code
    }

    suspend fun hostSession() {
        val state = dao.getCoupleState() ?: return
        refreshP2pIdentity(state)
        p2p.startHosting(state.pairingCode)
    }

    suspend fun joinPeerSession(ip: String, port: Int, pairingCode: String) {
        val state = dao.getCoupleState() ?: return
        val cleanCode = pairingCode.uppercase().trim()
        val updated = state.copy(
            pairingCode = cleanCode,
            coupleId = "cpl_${cleanCode.lowercase()}",
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updated)
        refreshP2pIdentity(updated)
        p2p.connectToPeer(ip, port, cleanCode)
    }

    fun startDiscovery() = p2p.startDiscovery()
    fun stopDiscovery() = p2p.stopDiscovery()
    fun disconnectPeer() = p2p.stopConnection()

    suspend fun startPublicTunnel() {
        val state = dao.getCoupleState() ?: return
        refreshP2pIdentity(state)
        p2p.startPublicTunnel(state.pairingCode)
    }

    fun stopPublicTunnel() = p2p.stopPublicTunnel()

    suspend fun updateMyProfile(name: String, statusText: String) {
        val state = dao.getCoupleState() ?: return
        val cleanName = name.trim().ifBlank { state.myName }
        val cleanStatus = statusText.trim().ifBlank { state.myStatusText }
        val updated = state.copy(
            myName = cleanName,
            myStatusText = cleanStatus,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updated)
        refreshP2pIdentity(updated)
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(CoupleMetaPayload(partnerName = cleanName, statusText = cleanStatus))
        )
        val synced = p2p.state.value.partnerOnline
        _toasts.emit(
            ToastEvent(
                title = "Profile Saved",
                subtitle = if (synced) "Synced with your partner" else "Saved on this device",
                kind = "INFO"
            )
        )
    }

    suspend fun updatePartnerDisplayName(name: String) {
        val state = dao.getCoupleState() ?: return
        dao.upsertCoupleState(state.copy(partnerName = name.trim().ifBlank { "Partner" }))
    }

    suspend fun updateStartDate(epochDay: Long) {
        val state = dao.getCoupleState() ?: return
        dao.upsertCoupleState(state.copy(startDateEpochDay = epochDay, updatedAt = System.currentTimeMillis()))
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(CoupleMetaPayload(startDateEpochDay = epochDay))
        )
    }

    suspend fun restoreMissedStreak(): Boolean {
        val state = dao.getCoupleState() ?: return false
        if (state.missedStreakCount <= 0 || state.gemBalance < 20) return false
        val updated = state.copy(
            streakCount = state.missedStreakCount,
            missedStreakCount = 0,
            lastStreakDateEpochDay = currentEpochDay() - 1L,
            gemBalance = state.gemBalance - 20,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updated)
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(CoupleMetaPayload(streakCount = updated.streakCount, lastStreakDateEpochDay = updated.lastStreakDateEpochDay))
        )
        _toasts.emit(ToastEvent(title = "Streak Restored!", subtitle = "${updated.streakCount}-day streak saved (-20 gems)", kind = "STREAK"))
        return true
    }

    suspend fun unlockPremiumDecks(): Boolean {
        val state = dao.getCoupleState() ?: return false
        if (state.isPremium) return true
        val cost = 20
        if (state.gemBalance < cost) {
            _toasts.emit(ToastEvent(title = "Need 20 Gems", subtitle = "Answer daily questions to earn +10 gems", kind = "ERROR"))
            return false
        }
        val updated = state.copy(
            isPremium = true,
            gemBalance = state.gemBalance - cost,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updated)
        p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(isPremium = true)))
        _toasts.emit(ToastEvent(title = "Plus Decks Unlocked!", subtitle = "Would You Rather & Deep Questions are open", kind = "STREAK"))
        return true
    }

    suspend fun setSharedPhotoFromUrl(url: String) {
        val clean = url.trim()
        val state = dao.getCoupleState() ?: return
        if (clean.isNotEmpty() &&
            !clean.startsWith("http://", ignoreCase = true) &&
            !clean.startsWith("https://", ignoreCase = true)
        ) {
            _toasts.emit(
                ToastEvent(
                    title = "Invalid URL",
                    subtitle = "Use a direct https:// or http:// image link",
                    kind = "ERROR"
                )
            )
            return
        }
        dao.upsertCoupleState(
            state.copy(sharedPhotoUrl = clean, sharedPhotoBase64 = "", updatedAt = System.currentTimeMillis())
        )
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(CoupleMetaPayload(sharedPhotoUrl = clean, sharedPhotoBase64 = ""))
        )
        _toasts.emit(
            if (clean.isEmpty()) {
                ToastEvent(title = "Photo Reset", subtitle = "Showing the default couple frame", kind = "INFO")
            } else {
                ToastEvent(title = "Shared Photo Updated", subtitle = "Synced directly to partner device", kind = "INFO")
            }
        )
    }

    suspend fun setSharedPhotoFromUri(uri: Uri) = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                val maxDim = 720
                val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                out.toByteArray()
            }
        }.getOrNull() ?: return@withContext

        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val state = dao.getCoupleState() ?: return@withContext
        dao.upsertCoupleState(
            state.copy(sharedPhotoBase64 = b64, sharedPhotoUrl = "", updatedAt = System.currentTimeMillis())
        )
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(CoupleMetaPayload(sharedPhotoBase64 = b64, sharedPhotoUrl = ""))
        )
        _toasts.emit(ToastEvent(title = "Shared Photo Updated", subtitle = "Synced directly to partner device", kind = "INFO"))
    }

    // ---------- Todos ----------

    suspend fun addTodo(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val state = dao.getCoupleState() ?: return
        val item = TodoItemEntity(
            id = "todo_${UUID.randomUUID().toString().take(8)}",
            title = clean,
            isCompleted = false,
            createdBy = state.myName,
            updatedAt = System.currentTimeMillis(),
            isDeleted = false
        )
        dao.upsertTodo(item)
        p2p.sendEnvelope(
            P2pTypes.TODO_UPSERT,
            todoAdapter.toJson(TodoPayload(item.id, item.title, item.isCompleted, item.createdBy, item.updatedAt, false))
        )
    }

    suspend fun toggleTodo(item: TodoItemEntity) {
        val updated = item.copy(isCompleted = !item.isCompleted, updatedAt = System.currentTimeMillis())
        dao.upsertTodo(updated)
        p2p.sendEnvelope(
            P2pTypes.TODO_UPSERT,
            todoAdapter.toJson(TodoPayload(updated.id, updated.title, updated.isCompleted, updated.createdBy, updated.updatedAt, false))
        )
    }

    suspend fun deleteTodo(item: TodoItemEntity) {
        val updated = item.copy(isDeleted = true, updatedAt = System.currentTimeMillis())
        dao.upsertTodo(updated)
        p2p.sendEnvelope(
            P2pTypes.TODO_UPSERT,
            todoAdapter.toJson(TodoPayload(updated.id, updated.title, updated.isCompleted, updated.createdBy, updated.updatedAt, true))
        )
    }

    // ---------- Affection Pings ----------

    suspend fun sendPing(type: String) {
        val state = dao.getCoupleState() ?: return
        val ping = PingEventEntity(
            id = "ping_${UUID.randomUUID().toString().take(8)}",
            type = type,
            fromDeviceId = state.myDeviceId,
            fromName = state.myName,
            createdAt = System.currentTimeMillis()
        )
        dao.insertPing(ping)
        p2p.sendEnvelope(
            P2pTypes.PING,
            pingAdapter.toJson(PingPayload(ping.id, ping.type, ping.fromDeviceId, ping.fromName, ping.createdAt))
        )
        val pretty = when (type) {
            "HUG" -> "Hug"
            "KISS" -> "Kiss"
            else -> "Wink"
        }
        val live = p2p.state.value.partnerOnline
        _toasts.emit(ToastEvent(title = "$pretty Sent!", subtitle = if (live) "Delivered live to ${state.partnerName}" else "Saved in your shared log", kind = "PING"))
    }

    // ---------- Thumb Touch ----------

    suspend fun setThumbHold(isHolding: Boolean) {
        val state = dao.getCoupleState() ?: return
        val now = if (isHolding) System.currentTimeMillis() else 0L
        val updated = state.copy(myHoldTimestamp = now)
        dao.upsertCoupleState(updated)
        p2p.sendEnvelope(P2pTypes.THUMB_HOLD, holdAdapter.toJson(ThumbHoldPayload(now)))

        if (isHolding && state.partnerHoldTimestamp > 0L && abs(now - state.partnerHoldTimestamp) < 10_000L) {
            _simultaneousTouch.emit(Unit)
        }
    }

    suspend fun sendThinkingOfYouCard() {
        val state = dao.getCoupleState() ?: return
        val now = System.currentTimeMillis()
        val thread = InboxThreadEntity(
            id = "toy_${UUID.randomUUID().toString().take(8)}",
            type = "THINKING_OF_YOU",
            title = "Thinking of you",
            prompt = "${state.myName} held the Thumb Touch card to send warmth your way.",
            myAnswer = "Sent a quiet pulse",
            partnerAnswer = "",
            createdAt = now,
            updatedAt = now
        )
        dao.upsertInboxThread(thread)
        p2p.sendEnvelope(
            P2pTypes.INBOX_THREAD,
            threadAdapter.toJson(
                InboxThreadPayload(
                    thread.id, thread.type, thread.title, thread.prompt,
                    thread.myAnswer, thread.partnerAnswer, thread.createdAt, thread.updatedAt
                )
            )
        )
        _toasts.emit(ToastEvent(title = "Thinking of you sent", subtitle = "Added to Private Inbox", kind = "PING"))
    }

    // ---------- Questions & Blind Answer ----------

    suspend fun loadQuestionsForDeck(deckId: String): List<QuestionEntity> {
        return dao.getAllQuestions().filter { it.deckId == deckId }
    }

    suspend fun submitAnswer(
        answerId: String,
        question: QuestionEntity,
        deckTitle: String,
        myAnswerText: String,
        dateKey: String = epochDayToDateKey(currentEpochDay())
    ) {
        val clean = myAnswerText.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = dao.getDailyAnswerById(answerId)
        val partnerAns = existing?.partnerAnswer.orEmpty()
        val bothAnswered = partnerAns.isNotBlank()

        val updated = DailyAnswerEntity(
            id = answerId,
            questionId = question.id,
            deckId = question.deckId,
            deckTitle = deckTitle,
            prompt = question.prompt,
            format = question.format,
            optionA = question.optionA,
            optionB = question.optionB,
            dateKey = dateKey,
            myAnswer = clean,
            partnerAnswer = partnerAns,
            myAnsweredAt = now,
            partnerAnsweredAt = existing?.partnerAnsweredAt ?: 0L,
            isRevealed = bothAnswered,
            updatedAt = now
        )
        dao.upsertDailyAnswer(updated)

        p2p.sendEnvelope(
            P2pTypes.DAILY_ANSWER,
            answerAdapter.toJson(
                DailyAnswerPayload(
                    updated.id, updated.questionId, updated.deckId, updated.deckTitle,
                    updated.prompt, updated.format, updated.optionA, updated.optionB,
                    updated.dateKey, clean, now, now
                )
            )
        )

        if (bothAnswered && existing?.isRevealed != true) {
            onQuestionRevealed(updated)
        } else {
            _toasts.emit(
                ToastEvent(
                    title = "Answer locked in!",
                    subtitle = "Stays blurred until partner answers too",
                    kind = "INFO"
                )
            )
        }
    }

    private suspend fun onQuestionRevealed(answer: DailyAnswerEntity) {
        val state = dao.getCoupleState() ?: return
        val today = currentEpochDay()
        val newStreak = if (state.lastStreakDateEpochDay < today) state.streakCount + 1 else state.streakCount
        val newGems = state.gemBalance + 10
        val updatedState = state.copy(
            streakCount = newStreak,
            lastStreakDateEpochDay = today,
            gemBalance = newGems,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertCoupleState(updatedState)

        val thread = InboxThreadEntity(
            id = "thread_${answer.id}",
            type = "QUESTION",
            title = answer.deckTitle,
            prompt = answer.prompt,
            myAnswer = answer.myAnswer,
            partnerAnswer = answer.partnerAnswer,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertInboxThread(thread)

        p2p.sendEnvelope(
            P2pTypes.INBOX_THREAD,
            threadAdapter.toJson(
                InboxThreadPayload(
                    thread.id, thread.type, thread.title, thread.prompt,
                    thread.myAnswer, thread.partnerAnswer, thread.createdAt, thread.updatedAt
                )
            )
        )
        p2p.sendEnvelope(
            P2pTypes.COUPLE_META,
            metaAdapter.toJson(
                CoupleMetaPayload(streakCount = newStreak, lastStreakDateEpochDay = today)
            )
        )
        _toasts.emit(ToastEvent(title = "Answers Revealed! +10 Gems", subtitle = "Streak is now $newStreak days", kind = "STREAK"))
    }

    suspend fun sendInboxReply(threadId: String, body: String) {
        val clean = body.trim()
        if (clean.isEmpty()) return
        val state = dao.getCoupleState() ?: return
        val reply = InboxReplyEntity(
            id = "rep_${UUID.randomUUID().toString().take(8)}",
            threadId = threadId,
            senderDeviceId = state.myDeviceId,
            senderName = state.myName,
            body = clean,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertReply(reply)
        p2p.sendEnvelope(
            P2pTypes.INBOX_REPLY,
            replyAdapter.toJson(InboxReplyPayload(reply.id, reply.threadId, reply.senderDeviceId, reply.senderName, reply.body, reply.createdAt))
        )
    }

    // ---------- Shared Drawing Board ----------

    suspend fun sendDrawing(strokes: List<DrawStroke>, caption: String = "") {
        val state = dao.getCoupleState() ?: return
        val json = strokeListAdapter.toJson(strokes)
        val now = System.currentTimeMillis()
        val snap = DrawingSnapshotEntity(
            id = "latest_board",
            strokesJson = json,
            senderDeviceId = state.myDeviceId,
            senderName = state.myName,
            caption = caption.ifBlank { "Shared doodle" },
            updatedAt = now
        )
        dao.upsertDrawing(snap)
        p2p.sendEnvelope(
            P2pTypes.DRAWING,
            drawingAdapter.toJson(DrawingPayload(snap.id, snap.strokesJson, snap.senderDeviceId, snap.senderName, snap.caption, now))
        )
        _toasts.emit(ToastEvent(title = "Drawing Shared", subtitle = "Updated on your Home Board", kind = "PING"))
    }

    fun decodeStrokes(json: String?): List<DrawStroke> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching { strokeListAdapter.fromJson(json) }.getOrNull().orEmpty()
    }

    // ---------- Date Ideas & Bucket List ----------

    suspend fun toggleSaveToBucketList(idea: DateIdeaEntity) {
        val now = System.currentTimeMillis()
        val newSaved = !idea.isSavedToBucket
        val updated = idea.copy(
            isSavedToBucket = newSaved,
            bucketStatus = if (newSaved) "PLANNED" else "NONE",
            updatedAt = now
        )
        dao.upsertDateIdea(updated)
        p2p.sendEnvelope(
            P2pTypes.DATE_IDEA_UPDATE,
            dateAdapter.toJson(DateIdeaPayload(updated.id, updated.isSavedToBucket, updated.bucketStatus, updated.targetDate, now))
        )
    }

    suspend fun updateBucketItem(idea: DateIdeaEntity, status: String, targetDate: String) {
        val now = System.currentTimeMillis()
        val updated = idea.copy(bucketStatus = status, targetDate = targetDate, updatedAt = now)
        dao.upsertDateIdea(updated)
        p2p.sendEnvelope(
            P2pTypes.DATE_IDEA_UPDATE,
            dateAdapter.toJson(DateIdeaPayload(updated.id, updated.isSavedToBucket, updated.bucketStatus, updated.targetDate, now))
        )
    }

    // ---------- Games ----------

    suspend fun sendGameInvite(gameName: String) {
        val state = dao.getCoupleState() ?: return
        dao.upsertCoupleState(state.copy(activeGameInvite = gameName, updatedAt = System.currentTimeMillis()))
        p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(activeGameInvite = gameName)))
        _toasts.emit(ToastEvent(title = "Invite Sent", subtitle = "Waiting in $gameName", kind = "INFO"))
    }

    suspend fun clearGameInvite() {
        val state = dao.getCoupleState() ?: return
        dao.upsertCoupleState(state.copy(activeGameInvite = ""))
        p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(activeGameInvite = "")))
    }

    fun decodeTtt(json: String?): TicTacToeState =
        if (json.isNullOrBlank()) TicTacToeState()
        else runCatching { tttAdapter.fromJson(json) }.getOrNull() ?: TicTacToeState()

    fun decodeC4(json: String?): ConnectFourState =
        if (json.isNullOrBlank()) ConnectFourState()
        else runCatching { c4Adapter.fromJson(json) }.getOrNull() ?: ConnectFourState()

    fun decodeDg(json: String?): DrawGuessState =
        if (json.isNullOrBlank()) DrawGuessState()
        else runCatching { dgAdapter.fromJson(json) }.getOrNull() ?: DrawGuessState()

    fun decodeTod(json: String?): TruthOrDareState =
        if (json.isNullOrBlank()) TruthOrDareState()
        else runCatching { todAdapter.fromJson(json) }.getOrNull() ?: TruthOrDareState()

    fun decodeRp(json: String?): RoleplayState =
        if (json.isNullOrBlank()) RoleplayState()
        else runCatching { rpAdapter.fromJson(json) }.getOrNull() ?: RoleplayState()

    fun decodeDice(json: String?): DesireDiceState =
        if (json.isNullOrBlank()) DesireDiceState()
        else runCatching { diceAdapter.fromJson(json) }.getOrNull() ?: DesireDiceState()

    fun decodeRoulette(json: String?): RouletteState =
        if (json.isNullOrBlank()) RouletteState()
        else runCatching { rouletteAdapter.fromJson(json) }.getOrNull() ?: RouletteState()

    suspend fun playTicTacToe(index: Int) {
        val state = dao.getCoupleState() ?: return
        val entity = dao.getGameState("TTT")
        val current = decodeTtt(entity?.stateJson)
        if (current.winnerSymbol.isNotEmpty() || index !in 0..8 || current.board[index].isNotEmpty()) return

        val board = current.board.toMutableList()
        board[index] = current.nextSymbol
        val (winner, winIndices) = GameLogic.checkTicTacToeWinner(board)
        val updated = current.copy(
            board = board,
            nextSymbol = if (current.nextSymbol == "X") "O" else "X",
            winnerSymbol = winner,
            winningIndices = winIndices
        )
        val winnerLabel = when (winner) {
            "X" -> "${state.myName} won!"
            "O" -> "${state.partnerName} won!"
            "DRAW" -> "It's a draw!"
            else -> ""
        }
        if (winner == "X") {
            val newWins = state.winsTttMe + 1
            dao.upsertCoupleState(state.copy(winsTttMe = newWins))
            p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(winsTtt = newWins)))
        } else if (winner == "O" && !state.isPaired) {
            dao.upsertCoupleState(state.copy(winsTttPartner = state.winsTttPartner + 1))
        }
        saveAndBroadcastGame("TTT", tttAdapter.toJson(updated), winnerLabel)
    }

    suspend fun resetTicTacToe() {
        saveAndBroadcastGame("TTT", tttAdapter.toJson(TicTacToeState()), "")
    }

    suspend fun playConnectFour(col: Int) {
        val state = dao.getCoupleState() ?: return
        val entity = dao.getGameState("C4")
        val current = decodeC4(entity?.stateJson)
        val next = GameLogic.dropConnectFourDisc(current, col) ?: return
        val winnerLabel = when (next.winnerColor) {
            "R" -> "${state.myName} won!"
            "Y" -> "${state.partnerName} won!"
            "DRAW" -> "It's a draw!"
            else -> ""
        }
        if (next.winnerColor == "R") {
            val newWins = state.winsC4Me + 1
            dao.upsertCoupleState(state.copy(winsC4Me = newWins))
            p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(winsC4 = newWins)))
        } else if (next.winnerColor == "Y" && !state.isPaired) {
            dao.upsertCoupleState(state.copy(winsC4Partner = state.winsC4Partner + 1))
        }
        saveAndBroadcastGame("C4", c4Adapter.toJson(next), winnerLabel)
    }

    suspend fun resetConnectFour() {
        saveAndBroadcastGame("C4", c4Adapter.toJson(ConnectFourState()), "")
    }

    suspend fun updateDrawGuessStrokes(strokes: List<DrawStroke>) {
        val entity = dao.getGameState("DG")
        val current = decodeDg(entity?.stateJson)
        val next = current.copy(strokes = strokes)
        saveAndBroadcastGame("DG", dgAdapter.toJson(next), if (next.solvedBy.isNotBlank()) "${next.solvedBy} guessed it!" else "")
    }

    suspend fun submitDrawGuess(guessText: String) {
        val clean = guessText.trim()
        if (clean.isEmpty()) return
        val state = dao.getCoupleState() ?: return
        val entity = dao.getGameState("DG")
        val current = decodeDg(entity?.stateJson)
        val isMatch = clean.equals(current.word, ignoreCase = true) ||
            current.word.equals(clean.removeSuffix("s"), ignoreCase = true)
        val msg = DrawGuessMessage(senderName = state.myName, text = clean, isCorrect = isMatch)
        val next = current.copy(
            guesses = current.guesses + msg,
            solvedBy = if (isMatch && current.solvedBy.isEmpty()) state.myName else current.solvedBy
        )
        if (isMatch && current.solvedBy.isEmpty()) {
            val newWins = state.winsDgMe + 1
            dao.upsertCoupleState(state.copy(winsDgMe = newWins))
            p2p.sendEnvelope(P2pTypes.COUPLE_META, metaAdapter.toJson(CoupleMetaPayload(winsDg = newWins)))
            _toasts.emit(ToastEvent(title = "Correct Guess!", subtitle = "The word was ${current.word}", kind = "STREAK"))
        }
        saveAndBroadcastGame("DG", dgAdapter.toJson(next), if (next.solvedBy.isNotBlank()) "${next.solvedBy} guessed it!" else "")
    }

    suspend fun nextDrawGuessRound(packKey: String = "COZY") {
        val deck = CoupleGameDecks.drawPackPrompts[packKey] ?: GameLogic.drawPrompts
        val (word, hint) = deck[Random.nextInt(deck.size)]
        saveAndBroadcastGame("DG", dgAdapter.toJson(DrawGuessState(word = word, hint = hint)), "")
    }

    // ---------- Truth or Dare ----------

    suspend fun setTodHeatLevel(level: String) {
        val current = decodeTod(dao.getGameState("TOD")?.stateJson)
        saveAndBroadcastGame("TOD", todAdapter.toJson(current.copy(heatLevel = level)), "")
    }

    suspend fun drawTodCard(type: String) {
        val state = dao.getCoupleState() ?: return
        val current = decodeTod(dao.getGameState("TOD")?.stateJson)
        val pickedType = if (type == "RANDOM") {
            if (Random.nextBoolean()) "TRUTH" else "DARE"
        } else type
        val baseList = if (pickedType == "TRUTH") {
            CoupleGameDecks.truths[current.heatLevel].orEmpty()
        } else {
            CoupleGameDecks.dares[current.heatLevel].orEmpty()
        }
        val customMatches = current.customPrompts
            .filter { it.type == pickedType && it.heatLevel == current.heatLevel }
            .map { it.prompt }
        val pool = (baseList + customMatches).ifEmpty { listOf("Share your sweetest thought about your partner.") }
        val candidates = pool.filter { it != current.currentPrompt }.ifEmpty { pool }
        val prompt = candidates[Random.nextInt(candidates.size)]
        val next = current.copy(
            activeType = pickedType,
            currentPrompt = prompt,
            turnName = state.myName
        )
        saveAndBroadcastGame("TOD", todAdapter.toJson(next), "$pickedType · ${current.heatLevel}")
    }

    suspend fun completeTodCard(status: String) {
        val state = dao.getCoupleState() ?: return
        val current = decodeTod(dao.getGameState("TOD")?.stateJson)
        if (current.currentPrompt.isBlank()) return
        val item = TodHistoryItem(
            type = current.activeType.ifBlank { "TRUTH" },
            heatLevel = current.heatLevel,
            prompt = current.currentPrompt,
            completedBy = state.myName,
            status = status
        )
        val next = current.copy(
            completedCount = if (status == "DONE") current.completedCount + 1 else current.completedCount,
            history = (current.history + item).takeLast(12),
            currentPrompt = "",
            activeType = "",
            turnName = state.partnerName
        )
        if (status == "DONE") {
            _toasts.emit(ToastEvent(title = "Dare Completed!", subtitle = "Nice one — partner's turn next", kind = "STREAK"))
        }
        saveAndBroadcastGame("TOD", todAdapter.toJson(next), "")
    }

    suspend fun addCustomTodPrompt(type: String, prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val current = decodeTod(dao.getGameState("TOD")?.stateJson)
        val added = CustomTodPrompt(type = type, heatLevel = current.heatLevel, prompt = clean)
        val next = current.copy(
            customPrompts = (current.customPrompts + added).takeLast(20),
            activeType = type,
            currentPrompt = clean
        )
        saveAndBroadcastGame("TOD", todAdapter.toJson(next), "Custom $type")
        _toasts.emit(ToastEvent(title = "Custom Card Added", subtitle = "Saved to ${current.heatLevel} deck", kind = "INFO"))
    }

    // ---------- Roleplay Scenarios ----------

    suspend fun setRoleplayCategory(category: String) {
        val current = decodeRp(dao.getGameState("RP")?.stateJson)
        saveAndBroadcastGame("RP", rpAdapter.toJson(current.copy(category = category)), "")
    }

    suspend fun loadRoleplayScenario(scenarioId: String) {
        val scenario = CoupleGameDecks.roleplayScenarios.firstOrNull { it.id == scenarioId }
            ?: CoupleGameDecks.roleplayScenarios.first()
        val current = decodeRp(dao.getGameState("RP")?.stateJson)
        val next = RoleplayState(
            category = current.category,
            scenarioId = scenario.id,
            title = scenario.title,
            vibe = scenario.vibe,
            setting = scenario.setting,
            roleA = scenario.roleA,
            roleB = scenario.roleB,
            opener = scenario.opener,
            activeTwist = "",
            swappedRoles = false,
            messages = emptyList()
        )
        saveAndBroadcastGame("RP", rpAdapter.toJson(next), scenario.title)
    }

    suspend fun swapRoleplayRoles() {
        val current = decodeRp(dao.getGameState("RP")?.stateJson)
        saveAndBroadcastGame("RP", rpAdapter.toJson(current.copy(swappedRoles = !current.swappedRoles)), current.title)
    }

    suspend fun dealRoleplayTwist() {
        val current = decodeRp(dao.getGameState("RP")?.stateJson)
        val scenario = CoupleGameDecks.roleplayScenarios.firstOrNull { it.id == current.scenarioId } ?: return
        val choices = scenario.twists.filter { it != current.activeTwist }.ifEmpty { scenario.twists }
        val twist = choices[Random.nextInt(choices.size)]
        saveAndBroadcastGame("RP", rpAdapter.toJson(current.copy(activeTwist = twist)), current.title)
    }

    suspend fun sendRoleplayMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val state = dao.getCoupleState() ?: return
        val current = decodeRp(dao.getGameState("RP")?.stateJson)
        val myRole = if (!current.swappedRoles) current.roleA else current.roleB
        val msg = RoleplayMessage(
            senderName = state.myName,
            roleLabel = myRole,
            text = clean,
            timestamp = System.currentTimeMillis()
        )
        val next = current.copy(messages = (current.messages + msg).takeLast(30))
        saveAndBroadcastGame("RP", rpAdapter.toJson(next), current.title)
    }

    // ---------- Desire Dice ----------

    suspend fun setDiceHeatLevel(level: String) {
        val current = decodeDice(dao.getGameState("DICE")?.stateJson)
        saveAndBroadcastGame("DICE", diceAdapter.toJson(current.copy(heatLevel = level)), "")
    }

    suspend fun rollDesireDice() {
        val state = dao.getCoupleState() ?: return
        val current = decodeDice(dao.getGameState("DICE")?.stateJson)
        val actions = CoupleGameDecks.diceActions[current.heatLevel].orEmpty().ifEmpty { listOf("Kiss") }
        val targets = CoupleGameDecks.diceTargets[current.heatLevel].orEmpty().ifEmpty { listOf("Cheek") }
        val durations = CoupleGameDecks.diceDurations[current.heatLevel].orEmpty().ifEmpty { listOf("15 seconds") }
        val action = actions[Random.nextInt(actions.size)]
        val target = targets[Random.nextInt(targets.size)]
        val duration = durations[Random.nextInt(durations.size)]
        val summary = "$action · $target · $duration"
        val next = current.copy(
            action = action,
            target = target,
            duration = duration,
            rolledBy = state.myName,
            rollCount = current.rollCount + 1,
            history = (current.history + summary).takeLast(6)
        )
        saveAndBroadcastGame("DICE", diceAdapter.toJson(next), summary)
    }

    // ---------- Love Roulette ----------

    suspend fun setRouletteHeatLevel(level: String) {
        val current = decodeRoulette(dao.getGameState("ROULETTE")?.stateJson)
        saveAndBroadcastGame(
            "ROULETTE",
            rouletteAdapter.toJson(current.copy(heatLevel = level, lastResult = "", selectedIndex = -1, completed = false)),
            ""
        )
    }

    suspend fun spinLoveRoulette() {
        val state = dao.getCoupleState() ?: return
        val current = decodeRoulette(dao.getGameState("ROULETTE")?.stateJson)
        val segments = CoupleGameDecks.rouletteSegments[current.heatLevel].orEmpty()
        if (segments.isEmpty()) return
        val idx = Random.nextInt(segments.size)
        val sliceDeg = 360f / segments.size
        // Rotate 5 full turns + align slice center under top pointer (270 deg)
        val targetCenter = idx * sliceDeg + sliceDeg / 2f
        val baseFull = ((current.rotationDegrees / 360f).toInt() + 5) * 360f
        val newRotation = baseFull + (360f - targetCenter)
        val result = segments[idx]
        val next = current.copy(
            selectedIndex = idx,
            rotationDegrees = newRotation,
            lastResult = result,
            spunBy = state.myName,
            completed = false,
            spinCount = current.spinCount + 1
        )
        saveAndBroadcastGame("ROULETTE", rouletteAdapter.toJson(next), result)
    }

    suspend fun completeRouletteChallenge() {
        val current = decodeRoulette(dao.getGameState("ROULETTE")?.stateJson)
        if (current.lastResult.isBlank()) return
        saveAndBroadcastGame("ROULETTE", rouletteAdapter.toJson(current.copy(completed = true)), "Done!")
        _toasts.emit(ToastEvent(title = "Challenge Complete!", subtitle = current.lastResult, kind = "STREAK"))
    }

    private suspend fun saveAndBroadcastGame(gameId: String, json: String, winnerLabel: String) {
        val state = dao.getCoupleState() ?: return
        val now = System.currentTimeMillis()
        val entity = GameStateEntity(
            id = gameId,
            stateJson = json,
            currentTurnDeviceId = state.myDeviceId,
            winnerLabel = winnerLabel,
            isActive = true,
            updatedAt = now
        )
        dao.upsertGameState(entity)
        p2p.sendEnvelope(
            P2pTypes.GAME_STATE,
            gameAdapter.toJson(GameStatePayload(gameId, json, state.myDeviceId, winnerLabel, true, now))
        )
    }

    companion object {
        fun generatePairingCode(): String {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        }

        fun currentEpochDay(): Long {
            val cal = Calendar.getInstance()
            val millis = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
            return millis / 86_400_000L
        }

        fun epochDayToDateKey(epochDay: Long): String {
            val cal = Calendar.getInstance().apply {
                timeInMillis = epochDay * 86_400_000L
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            return "%04d-%02d-%02d".format(y, m, d)
        }
    }
}
