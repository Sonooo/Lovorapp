package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LovoraDao {
    // Couple State
    @Query("SELECT * FROM couple_state WHERE id = 'couple_singleton' LIMIT 1")
    fun observeCoupleState(): Flow<CoupleStateEntity?>

    @Query("SELECT * FROM couple_state WHERE id = 'couple_singleton' LIMIT 1")
    suspend fun getCoupleState(): CoupleStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCoupleState(state: CoupleStateEntity)

    // Todos
    @Query("SELECT * FROM todos WHERE isDeleted = 0 ORDER BY isCompleted ASC, updatedAt DESC")
    fun observeTodos(): Flow<List<TodoItemEntity>>

    @Query("SELECT * FROM todos")
    suspend fun getAllTodosRaw(): List<TodoItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodo(todo: TodoItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodos(todos: List<TodoItemEntity>)

    // Pings
    @Query("SELECT * FROM pings ORDER BY createdAt DESC LIMIT 20")
    fun observeRecentPings(): Flow<List<PingEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPing(ping: PingEventEntity)

    // Decks & Questions
    @Query("SELECT * FROM question_decks ORDER BY orderIndex ASC")
    fun observeDecks(): Flow<List<QuestionDeckEntity>>

    @Query("SELECT COUNT(*) FROM question_decks")
    suspend fun getDeckCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDecks(decks: List<QuestionDeckEntity>)

    @Query("SELECT * FROM questions WHERE deckId = :deckId ORDER BY orderIndex ASC")
    fun observeQuestionsForDeck(deckId: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions ORDER BY deckId ASC, orderIndex ASC")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    // Daily Answers
    @Query("SELECT * FROM daily_answers ORDER BY updatedAt DESC")
    fun observeDailyAnswers(): Flow<List<DailyAnswerEntity>>

    @Query("SELECT * FROM daily_answers WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyAnswerForDate(dateKey: String): Flow<DailyAnswerEntity?>

    @Query("SELECT * FROM daily_answers WHERE id = :id LIMIT 1")
    suspend fun getDailyAnswerById(id: String): DailyAnswerEntity?

    @Query("SELECT * FROM daily_answers")
    suspend fun getAllDailyAnswers(): List<DailyAnswerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyAnswer(answer: DailyAnswerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyAnswers(answers: List<DailyAnswerEntity>)

    // Inbox Threads & Replies
    @Query("SELECT * FROM inbox_threads ORDER BY updatedAt DESC")
    fun observeInboxThreads(): Flow<List<InboxThreadEntity>>

    @Query("SELECT * FROM inbox_threads")
    suspend fun getAllInboxThreads(): List<InboxThreadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInboxThread(thread: InboxThreadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInboxThreads(threads: List<InboxThreadEntity>)

    @Query("SELECT * FROM inbox_replies ORDER BY createdAt ASC")
    fun observeAllReplies(): Flow<List<InboxReplyEntity>>

    @Query("SELECT * FROM inbox_replies")
    suspend fun getAllReplies(): List<InboxReplyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReply(reply: InboxReplyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReplies(replies: List<InboxReplyEntity>)

    // Drawings
    @Query("SELECT * FROM drawings ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatestDrawing(): Flow<DrawingSnapshotEntity?>

    @Query("SELECT * FROM drawings ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestDrawing(): DrawingSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDrawing(drawing: DrawingSnapshotEntity)

    // Date Ideas & Bucket List
    @Query("SELECT * FROM date_ideas ORDER BY category ASC, title ASC")
    fun observeDateIdeas(): Flow<List<DateIdeaEntity>>

    @Query("SELECT COUNT(*) FROM date_ideas")
    suspend fun getDateIdeaCount(): Int

    @Query("SELECT * FROM date_ideas")
    suspend fun getAllDateIdeas(): List<DateIdeaEntity>

    @Query("SELECT * FROM date_ideas WHERE id = :id LIMIT 1")
    suspend fun getDateIdeaById(id: String): DateIdeaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDateIdea(idea: DateIdeaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDateIdeas(ideas: List<DateIdeaEntity>)

    // Games
    @Query("SELECT * FROM game_states")
    fun observeGameStates(): Flow<List<GameStateEntity>>

    @Query("SELECT * FROM game_states WHERE id = :gameId LIMIT 1")
    suspend fun getGameState(gameId: String): GameStateEntity?

    @Query("SELECT * FROM game_states")
    suspend fun getAllGameStates(): List<GameStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameState(state: GameStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameStates(states: List<GameStateEntity>)
}
