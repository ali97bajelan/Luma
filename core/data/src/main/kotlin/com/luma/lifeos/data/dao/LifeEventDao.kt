package com.luma.lifeos.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.luma.lifeos.data.entity.EventWithDetails
import com.luma.lifeos.data.entity.LifeEventEntity
import com.luma.lifeos.data.entity.SummarySource
import com.luma.lifeos.domain.model.EventSource
import com.luma.lifeos.domain.usage.APP_USAGE_DISPLAY_THRESHOLD_MILLIS
import kotlinx.coroutines.flow.Flow

// Missing usage details are unavailable, not a measured value. Apply before LIMIT/OFFSET.
private const val TIMELINE_VISIBLE = """(type != 'APP_USAGE' OR (:showAppUsage AND EXISTS (
    SELECT 1 FROM app_usage_record WHERE life_event_id = life_event.id AND duration_ms > $APP_USAGE_DISPLAY_THRESHOLD_MILLIS)))"""

/** Low-level operations: application writes go through the transactional repositories. */
@Dao
interface LifeEventDao {
    @Query("""SELECT created_at FROM life_event WHERE source = 'MANUAL' AND type IN ('MOOD', 'MEMORY')
        UNION ALL SELECT created_at FROM todo_task
        UNION ALL SELECT completed_at FROM todo_task WHERE completed_at IS NOT NULL
        UNION ALL SELECT created_at FROM habit
        UNION ALL SELECT l.recorded_at FROM habit_log l
        WHERE (SELECT COUNT(*) FROM habit_log prior
            WHERE prior.habit_id = l.habit_id AND prior.habit_date = l.habit_date
            AND (prior.recorded_at < l.recorded_at OR (prior.recorded_at = l.recorded_at AND prior.id <= l.id))) =
            (SELECT target FROM habit_schedule s WHERE s.habit_id = l.habit_id
             AND s.effective_from <= l.habit_date ORDER BY s.effective_from DESC LIMIT 1)
        UNION ALL SELECT started_at_seconds * 1000 FROM focus_session""")
    fun observeActivityInstants(): Flow<List<Long>>

    @Transaction
    @Query("""SELECT id, occurred_at FROM life_event
        WHERE type != 'APP_USAGE' AND (
            (occurred_at >= :previousStart AND occurred_at < :previousEnd) OR
            (occurred_at >= :currentStart AND occurred_at < :currentEnd)
        ) AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS
            (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id)))
        ORDER BY occurred_at, id""")
    suspend fun reviewSources(
        previousStart: Long,
        previousEnd: Long,
        currentStart: Long,
        currentEnd: Long,
        includeMemory: Boolean = true,
    ): List<com.luma.lifeos.data.entity.ReviewSource>

    @Query("""SELECT app_usage_record.*, life_event.metadata_json FROM app_usage_record
        INNER JOIN life_event ON life_event.id = app_usage_record.life_event_id
        WHERE life_event.source = 'USAGE_STATS' AND life_event.source_ref LIKE 'usage:daily:%'
        AND bucket_start >= :start AND bucket_start < :end ORDER BY bucket_start, package_name""")
    suspend fun nativeUsageSources(start: Long, end: Long): List<com.luma.lifeos.data.entity.NativeUsageSource>

    @Transaction
    @Query("SELECT id, occurred_at, metadata_json FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND type != 'APP_USAGE' AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id))) ORDER BY occurred_at, id")
    suspend fun summarySources(start: Long, end: Long, includeMemory: Boolean = true): List<SummarySource>

    @Transaction
    @Query("""SELECT id, occurred_at, metadata_json FROM life_event WHERE id IN
        (SELECT life_event_id FROM app_usage_record WHERE bucket_start >= :start AND bucket_start < :end)
        ORDER BY occurred_at, id""")
    suspend fun summaryUsageSources(start: Long, end: Long): List<SummarySource>

    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end ORDER BY occurred_at, id")
    fun observe(start: Long, end: Long): Flow<List<LifeEventEntity>>

    @Transaction
    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end ORDER BY occurred_at, id")
    fun observeDetails(start: Long, end: Long): Flow<List<EventWithDetails>>

    @Transaction
    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id))) ORDER BY occurred_at, id")
    fun observeVisibleDetails(start: Long, end: Long, includeMemory: Boolean): Flow<List<EventWithDetails>>

    @Transaction
    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end ORDER BY occurred_at, id")
    suspend fun details(start: Long, end: Long): List<EventWithDetails>

    @Transaction
    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id) ORDER BY occurred_at, id")
    fun observeMemories(start: Long, end: Long): Flow<List<EventWithDetails>>

    @Transaction
    @Query("""SELECT * FROM life_event
        WHERE type IN (:eventTypes)
          AND EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id)
        ORDER BY occurred_at DESC, id DESC LIMIT :limit""")
    fun observeMemoryLibrary(eventTypes: List<String>, limit: Int): Flow<List<EventWithDetails>>

    @Transaction
    @Query("SELECT * FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND " + TIMELINE_VISIBLE +
        " AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS " +
        "(SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id))) ORDER BY occurred_at DESC, id DESC LIMIT :limit OFFSET :offset")
    suspend fun pageDetails(start: Long, end: Long, offset: Int, limit: Int, showAppUsage: Boolean,
        includeMemory: Boolean = true): List<EventWithDetails>

    @Query("SELECT COUNT(*) FROM life_event WHERE occurred_at >= :start AND occurred_at < :end")
    suspend fun countDay(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND " + TIMELINE_VISIBLE +
        " AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS " +
        "(SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id)))")
    suspend fun countTimelineRows(start: Long, end: Long, showAppUsage: Boolean,
        includeMemory: Boolean = true): Int

    @Query("SELECT COUNT(*) FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND type != 'APP_USAGE'")
    suspend fun countDayEvents(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM life_event WHERE occurred_at >= :start AND occurred_at < :end AND type != 'APP_USAGE' AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id)))")
    suspend fun countDayEventsVisible(start: Long, end: Long, includeMemory: Boolean): Int

    @Query("SELECT * FROM life_event WHERE id = :id")
    suspend fun get(id: String): LifeEventEntity?

    @Transaction
    @Query("SELECT * FROM life_event WHERE id = :id")
    suspend fun getDetails(id: String): EventWithDetails?

    @Transaction
    @Query("SELECT * FROM life_event WHERE id IN (:ids)")
    suspend fun detailsByIds(ids: List<String>): List<EventWithDetails>

    @Transaction
    @Query("SELECT * FROM life_event WHERE id IN (:ids) AND (:includeMemory OR (type NOT IN ('MEMORY', 'JOURNAL') AND NOT EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id))) ORDER BY occurred_at, id")
    suspend fun detailsByIdsVisible(ids: List<String>, includeMemory: Boolean): List<EventWithDetails>

    @Query("""SELECT type,
        EXISTS (SELECT 1 FROM memory WHERE memory.life_event_id = life_event.id) AS has_memory_marker,
        EXISTS (SELECT 1 FROM event_person WHERE event_person.event_id = life_event.id) AS has_people
        FROM life_event WHERE id = :id""")
    suspend fun classification(id: String): com.luma.lifeos.data.entity.EventClassificationRow?

    @Query("SELECT * FROM life_event WHERE source = :source AND source_ref = :reference LIMIT 1")
    suspend fun findBySource(source: EventSource, reference: String): LifeEventEntity?

    @Insert suspend fun insert(event: LifeEventEntity)
    @Update suspend fun update(event: LifeEventEntity)
    @Query("DELETE FROM life_event WHERE id = :id") suspend fun delete(id: String)
}
