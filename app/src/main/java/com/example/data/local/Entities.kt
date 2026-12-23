package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "couple_state")
data class CoupleStateEntity(
    @PrimaryKey val id: String = SINGLETON_ID,
    val coupleId: String = "",
    val pairingCode: String = "",
    val myDeviceId: String = "",
    val myName: String = "You",
    val partnerDeviceId: String = "",
    val partnerName: String = "Partner",
    val startDateEpochDay: Long = 0L,
    val streakCount: Int = 0,
    val missedStreakCount: Int = 0,
    val lastStreakDateEpochDay: Long = 0L,
    val gemBalance: Int = 20,
    val lastDailyGemDateEpochDay: Long = 0L,
    val isPremium: Boolean = false,
    val sharedPhotoBase64: String = "",
    val sharedPhotoUrl: String = "",
    val myStatusText: String = "Thinking of you",
    val partnerStatusText: String = "Waiting to pair",
    val myHoldTimestamp: Long = 0L,
    val partnerHoldTimestamp: Long = 0L,
    val winsTttMe: Int = 0,
    val winsTttPartner: Int = 0,
    val winsC4Me: Int = 0,
    val winsC4Partner: Int = 0,
    val winsDgMe: Int = 0,
    val winsDgPartner: Int = 0,
    val isPaired: Boolean = false,
    val activeGameInvite: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = "couple_singleton"
    }
}

@Entity(tableName = "todos")
data class TodoItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isCompleted: Boolean = false,
    val createdBy: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Entity(tableName = "pings")
data class PingEventEntity(
    @PrimaryKey val id: String,
    val type: String, // "HUG", "KISS", "WINK"
    val fromDeviceId: String,
    val fromName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "question_decks")
data class QuestionDeckEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val isPremium: Boolean,
    val orderIndex: Int
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val prompt: String,
    val format: String, // "OPEN", "THIS_OR_THAT", "GUESS_WHO"
    val optionA: String = "",
    val optionB: String = "",
    val orderIndex: Int = 0
)

@Entity(tableName = "daily_answers")
data class DailyAnswerEntity(
    @PrimaryKey val id: String, // dateKey_questionId or deck_questionId
    val questionId: String,
    val deckId: String,
    val deckTitle: String,
    val prompt: String,
    val format: String,
    val optionA: String = "",
    val optionB: String = "",
    val dateKey: String,
    val myAnswer: String = "",
    val partnerAnswer: String = "",
    val myAnsweredAt: Long = 0L,
    val partnerAnsweredAt: Long = 0L,
    val isRevealed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inbox_threads")
data class InboxThreadEntity(
    @PrimaryKey val id: String,
    val type: String, // "QUESTION", "THINKING_OF_YOU", "DRAWING"
    val title: String,
    val prompt: String,
    val myAnswer: String = "",
    val partnerAnswer: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inbox_replies")
data class InboxReplyEntity(
    @PrimaryKey val id: String,
    val threadId: String,
    val senderDeviceId: String,
    val senderName: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "drawings")
data class DrawingSnapshotEntity(
    @PrimaryKey val id: String,
    val strokesJson: String,
    val senderDeviceId: String,
    val senderName: String,
    val caption: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "date_ideas")
data class DateIdeaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val energyLevel: String, // "LOW", "MEDIUM", "HIGH"
    val isLongDistance: Boolean,
    val isSavedToBucket: Boolean = false,
    val bucketStatus: String = "NONE", // "NONE", "PLANNED", "COMPLETED"
    val targetDate: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_states")
data class GameStateEntity(
    @PrimaryKey val id: String, // "TTT", "C4", "DG"
    val stateJson: String,
    val currentTurnDeviceId: String = "",
    val winnerLabel: String = "",
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
