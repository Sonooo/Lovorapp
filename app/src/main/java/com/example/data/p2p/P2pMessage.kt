package com.example.data.p2p

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class P2pEnvelope(
    val type: String,
    val senderDeviceId: String,
    val senderName: String,
    val pairingCode: String,
    val payloadJson: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class HelloPayload(
    val coupleId: String,
    val startDateEpochDay: Long,
    val statusText: String,
    val isPremium: Boolean
)

@JsonClass(generateAdapter = true)
data class CoupleMetaPayload(
    val startDateEpochDay: Long? = null,
    val statusText: String? = null,
    val partnerName: String? = null,
    val streakCount: Int? = null,
    val lastStreakDateEpochDay: Long? = null,
    val isPremium: Boolean? = null,
    val sharedPhotoBase64: String? = null,
    val sharedPhotoUrl: String? = null,
    val activeGameInvite: String? = null,
    val winsTtt: Int? = null,
    val winsC4: Int? = null,
    val winsDg: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class TodoPayload(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val createdBy: String,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@JsonClass(generateAdapter = true)
data class PingPayload(
    val id: String,
    val type: String,
    val fromDeviceId: String,
    val fromName: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class ThumbHoldPayload(
    val holdTimestamp: Long
)

@JsonClass(generateAdapter = true)
data class DailyAnswerPayload(
    val id: String,
    val questionId: String,
    val deckId: String,
    val deckTitle: String,
    val prompt: String,
    val format: String,
    val optionA: String,
    val optionB: String,
    val dateKey: String,
    val senderAnswer: String,
    val senderAnsweredAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class InboxThreadPayload(
    val id: String,
    val type: String,
    val title: String,
    val prompt: String,
    val senderAnswer: String,
    val receiverAnswer: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class InboxReplyPayload(
    val id: String,
    val threadId: String,
    val senderDeviceId: String,
    val senderName: String,
    val body: String,
    val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class DrawingPayload(
    val id: String,
    val strokesJson: String,
    val senderDeviceId: String,
    val senderName: String,
    val caption: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class DateIdeaPayload(
    val id: String,
    val isSavedToBucket: Boolean,
    val bucketStatus: String,
    val targetDate: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class GameStatePayload(
    val id: String,
    val stateJson: String,
    val currentTurnDeviceId: String,
    val winnerLabel: String,
    val isActive: Boolean,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class FullSyncPayload(
    val meta: CoupleMetaPayload,
    val todos: List<TodoPayload>,
    val dailyAnswers: List<DailyAnswerPayload>,
    val threads: List<InboxThreadPayload>,
    val replies: List<InboxReplyPayload>,
    val latestDrawing: DrawingPayload?,
    val dateIdeas: List<DateIdeaPayload>,
    val games: List<GameStatePayload>
)

@JsonClass(generateAdapter = true)
data class StrokePoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class DrawStroke(
    val colorHex: Long,
    val strokeWidth: Float,
    val points: List<StrokePoint>
)

object P2pTypes {
    const val HELLO = "HELLO"
    const val HELLO_ACK = "HELLO_ACK"
    const val PAIR_REJECTED = "PAIR_REJECTED"
    const val HEARTBEAT = "HEARTBEAT"
    const val COUPLE_META = "COUPLE_META"
    const val TODO_UPSERT = "TODO_UPSERT"
    const val PING = "PING"
    const val THUMB_HOLD = "THUMB_HOLD"
    const val DAILY_ANSWER = "DAILY_ANSWER"
    const val INBOX_THREAD = "INBOX_THREAD"
    const val INBOX_REPLY = "INBOX_REPLY"
    const val DRAWING = "DRAWING"
    const val DATE_IDEA_UPDATE = "DATE_IDEA_UPDATE"
    const val GAME_STATE = "GAME_STATE"
    const val FULL_SYNC = "FULL_SYNC"
}
