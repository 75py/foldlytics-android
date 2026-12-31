package com.nagopy.android.foldlytics.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nagopy.android.foldlytics.model.DailyAppUsageSummary
import com.nagopy.android.foldlytics.model.DailyPostureSummary
import com.nagopy.android.foldlytics.model.DisplayConfiguration
import com.nagopy.android.foldlytics.model.InnerDisplaySession
import com.nagopy.android.foldlytics.model.PostureCheckpoint
import com.nagopy.android.foldlytics.model.PostureCheckpointSource
import com.nagopy.android.foldlytics.model.UsageRecord
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(
    tableName = "usage_events",
    indices = [
        Index(value = ["timestamp_millis", "sequence_at_timestamp"]),
        Index(value = ["raw_event_type", "timestamp_millis"]),
        Index(
            value = [
                "package_name",
                "class_name",
                "raw_event_type",
                "timestamp_millis",
                "sequence_at_timestamp",
            ],
        ),
    ],
)
data class UsageEventEntity(
    @PrimaryKey
    @ColumnInfo(name = "event_key")
    val eventKey: String,
    @ColumnInfo(name = "timestamp_millis")
    val timestampMillis: Long,
    @ColumnInfo(name = "sequence_at_timestamp")
    val sequenceAtTimestamp: Int,
    @ColumnInfo(name = "raw_event_type")
    val rawEventType: Int,
    @ColumnInfo(name = "package_name")
    val packageName: String?,
    @ColumnInfo(name = "class_name")
    val className: String?,
    @ColumnInfo(name = "has_configuration")
    val hasConfiguration: Boolean,
    @ColumnInfo(name = "screen_width_dp")
    val screenWidthDp: Int?,
    @ColumnInfo(name = "screen_height_dp")
    val screenHeightDp: Int?,
    @ColumnInfo(name = "smallest_screen_width_dp")
    val smallestScreenWidthDp: Int?,
    @ColumnInfo(name = "orientation")
    val orientation: Int?,
    @ColumnInfo(name = "density_dpi")
    val densityDpi: Int?,
)

@Entity(tableName = "usage_sync_state")
data class UsageSyncStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "singleton_id")
    val singletonId: Int = SINGLETON_ID,
    @ColumnInfo(name = "last_successful_end_millis")
    val lastSuccessfulEndMillis: Long,
    @ColumnInfo(name = "last_successful_at_millis")
    val lastSuccessfulAtMillis: Long,
    @ColumnInfo(name = "last_query_begin_millis")
    val lastQueryBeginMillis: Long,
    @ColumnInfo(name = "last_inserted_event_count")
    val lastInsertedEventCount: Int,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "posture_checkpoints",
    indices = [Index(value = ["timestamp_millis"])],
)
data class PostureCheckpointEntity(
    @PrimaryKey
    @ColumnInfo(name = "checkpoint_key")
    val checkpointKey: String,
    @ColumnInfo(name = "timestamp_millis")
    val timestampMillis: Long,
    @ColumnInfo(name = "screen_width_dp")
    val screenWidthDp: Int,
    @ColumnInfo(name = "screen_height_dp")
    val screenHeightDp: Int,
    @ColumnInfo(name = "smallest_screen_width_dp")
    val smallestScreenWidthDp: Int,
    @ColumnInfo(name = "orientation")
    val orientation: Int,
    @ColumnInfo(name = "density_dpi")
    val densityDpi: Int,
    @ColumnInfo(name = "source")
    val source: String,
)

@Entity(tableName = "daily_posture_summary")
data class DailyPostureSummaryEntity(
    @PrimaryKey
    @ColumnInfo(name = "day_start_millis")
    val dayStartMillis: Long,
    @ColumnInfo(name = "day_end_millis")
    val dayEndMillis: Long,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "cover_millis")
    val coverMillis: Long,
    @ColumnInfo(name = "inner_millis")
    val innerMillis: Long,
    @ColumnInfo(name = "excluded_millis")
    val excludedMillis: Long,
    @ColumnInfo(name = "opened_count")
    val openedCount: Int,
    @ColumnInfo(name = "closed_count")
    val closedCount: Int,
    @ColumnInfo(name = "evidence_gap_count")
    val evidenceGapCount: Int,
)

@Entity(
    tableName = "daily_app_usage_summary",
    primaryKeys = ["day_start_millis", "package_name"],
    indices = [Index(value = ["package_name"])],
)
data class DailyAppUsageSummaryEntity(
    @ColumnInfo(name = "day_start_millis")
    val dayStartMillis: Long,
    @ColumnInfo(name = "day_end_millis")
    val dayEndMillis: Long,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "cover_millis")
    val coverMillis: Long,
    @ColumnInfo(name = "inner_millis")
    val innerMillis: Long,
    @ColumnInfo(name = "excluded_millis")
    val excludedMillis: Long,
)

@Entity(
    tableName = "inner_display_sessions",
    primaryKeys = ["opened_at_millis", "opened_sequence_at_timestamp"],
    indices = [
        Index(value = ["closed_at_millis"]),
    ],
)
data class InnerDisplaySessionEntity(
    @ColumnInfo(name = "opened_at_millis")
    val openedAtMillis: Long,
    @ColumnInfo(name = "opened_sequence_at_timestamp")
    val openedSequenceAtTimestamp: Int,
    @ColumnInfo(name = "closed_at_millis")
    val closedAtMillis: Long?,
    @ColumnInfo(name = "inner_active_millis")
    val innerActiveMillis: Long,
)

@Entity(
    tableName = "inner_display_session_app_usage",
    primaryKeys = [
        "opened_at_millis",
        "opened_sequence_at_timestamp",
        "package_name",
    ],
    foreignKeys = [
        ForeignKey(
            entity = InnerDisplaySessionEntity::class,
            parentColumns = ["opened_at_millis", "opened_sequence_at_timestamp"],
            childColumns = ["opened_at_millis", "opened_sequence_at_timestamp"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["opened_at_millis", "opened_sequence_at_timestamp"]),
        Index(value = ["package_name"]),
    ],
)
data class InnerDisplaySessionAppUsageEntity(
    @ColumnInfo(name = "opened_at_millis")
    val openedAtMillis: Long,
    @ColumnInfo(name = "opened_sequence_at_timestamp")
    val openedSequenceAtTimestamp: Int,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "inner_active_millis")
    val innerActiveMillis: Long,
)

data class AggregatedAppUsage(
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "cover_millis")
    val coverMillis: Long,
    @ColumnInfo(name = "inner_millis")
    val innerMillis: Long,
    @ColumnInfo(name = "excluded_millis")
    val excludedMillis: Long,
)

@Entity(tableName = "daily_summary_state")
data class DailySummaryStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "singleton_id")
    val singletonId: Int = SINGLETON_ID,
    @ColumnInfo(name = "last_aggregated_through_millis")
    val lastAggregatedThroughMillis: Long,
    @ColumnInfo(name = "calibration_key")
    val calibrationKey: String,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "checkpoint_revision")
    val checkpointRevision: Long,
    @ColumnInfo(name = "aggregation_version")
    val aggregationVersion: Int,
    @ColumnInfo(name = "last_aggregated_sync_history_id", defaultValue = "0")
    val lastAggregatedSyncHistoryId: Long = 0L,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "sync_history",
    indices = [
        Index(value = ["attempted_at_millis"]),
        Index(value = ["device_state_observed_at_millis"]),
    ],
)
data class SyncHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "attempted_at_millis")
    val attemptedAtMillis: Long,
    @ColumnInfo(name = "query_begin_millis")
    val queryBeginMillis: Long,
    @ColumnInfo(name = "query_end_millis")
    val queryEndMillis: Long,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "read_event_count")
    val readEventCount: Int,
    @ColumnInfo(name = "inserted_event_count")
    val insertedEventCount: Int,
    @ColumnInfo(name = "device_state_observed_at_millis")
    val deviceStateObservedAtMillis: Long? = null,
    @ColumnInfo(name = "screen_interactive")
    val screenInteractive: Boolean? = null,
    @ColumnInfo(name = "keyguard_hidden")
    val keyguardHidden: Boolean? = null,
)

/**
 * A compact analyzer seed for one UTC midnight. Rows are invalidated by triggers whenever a usage
 * event before the boundary is inserted, updated or deleted.
 */
@Entity(tableName = "analysis_seed_snapshots")
data class AnalysisSeedSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "boundary_millis")
    val boundaryMillis: Long,
    @ColumnInfo(name = "last_collection_gap_start_millis")
    val lastCollectionGapStartMillis: Long?,
    @ColumnInfo(name = "compaction_version")
    val compactionVersion: Int,
)

/**
 * Counts every insert, update and delete of a usage event, maintained by
 * [AnalysisSeedSnapshotTriggers]. Two reads that see the same revision saw the same events.
 */
@Entity(tableName = "usage_event_revision")
data class UsageEventRevisionEntity(
    @PrimaryKey
    @ColumnInfo(name = "singleton_id")
    val singletonId: Int = SINGLETON_ID,
    @ColumnInfo(name = "revision")
    val revision: Long,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "analysis_seed_snapshot_events",
    primaryKeys = ["boundary_millis", "event_key"],
)
data class AnalysisSeedSnapshotEventEntity(
    @ColumnInfo(name = "boundary_millis")
    val boundaryMillis: Long,
    @ColumnInfo(name = "event_key")
    val eventKey: String,
)

@Dao
interface UsageEventDao {
    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis >= :beginMillis AND timestamp_millis < :endMillis
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadEvents(beginMillis: Long, endMillis: Long): List<UsageEventEntity>

    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis >= :beginMillis AND timestamp_millis < :endMillis
            AND raw_event_type IN (:rawEventTypes)
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadDeviceEvents(
        beginMillis: Long,
        endMillis: Long,
        rawEventTypes: List<Int>,
    ): List<UsageEventEntity>

    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis < :endMillis
            AND raw_event_type IN (:rawEventTypes)
            AND timestamp_millis = (
                SELECT MAX(timestamp_millis) FROM usage_events
                WHERE timestamp_millis < :endMillis
                    AND raw_event_type IN (:rawEventTypes)
            )
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadLatestDeviceEventsBefore(
        endMillis: Long,
        rawEventTypes: List<Int>,
    ): List<UsageEventEntity>

    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis < :endMillis
            AND raw_event_type IN (:rawEventTypes)
            AND package_name IS NOT NULL
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadActivityEventsBefore(
        endMillis: Long,
        rawEventTypes: List<Int>,
    ): List<UsageEventEntity>

    @Transaction
    suspend fun loadUsageEventsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
    ): List<UsageEventEntity> {
        val seeds = buildList {
            StoredUsageEventTypes.latestDeviceStateGroups.forEach { eventTypes ->
                addAll(loadLatestDeviceEventsBefore(beginMillis, eventTypes))
            }
            // A latest-only configuration can omit unchanged dimensions. Replay the history,
            // including resets, so old dimensions cannot leak across a device restart.
            addAll(loadDeviceEvents(0L, beginMillis, StoredUsageEventTypes.postureEvidence))
            addAll(loadActivityEventsBefore(beginMillis, StoredUsageEventTypes.activity))
        }
        return seeds.distinctBy(UsageEventEntity::eventKey) +
            loadDeviceEvents(beginMillis, endMillis, StoredUsageEventTypes.all)
    }

    /**
     * Returns the same analyzer input as [loadUsageEventsForAnalysis], except that history before
     * the UTC midnight at or before [beginMillis] is replaced by a persisted compact seed. The seed
     * is advanced from the newest valid snapshot, so repeated loads read a bounded span of rows.
     *
     * [collectionGapStarts] must be the gaps the caller applies; a snapshot is reused only while
     * the latest gap before its boundary is unchanged. Without the invalidation triggers, for
     * example in a database built without [AnalysisSeedSnapshotTriggers.callback], this falls back
     * to the full read.
     */
    @Transaction
    suspend fun loadBoundedUsageEventsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
        collectionGapStarts: List<Long>,
    ): List<UsageEventEntity> {
        if (countAnalysisSeedSnapshotTriggers() != AnalysisSeedSnapshotTriggers.names.size) {
            return loadUsageEventsForAnalysis(beginMillis, endMillis)
        }
        val boundary = analysisSeedBoundaryAtOrBefore(beginMillis)
        val seed = loadOrBuildAnalysisSeed(boundary, collectionGapStarts)
        val seeds = buildList {
            StoredUsageEventTypes.latestDeviceStateGroups.forEach { eventTypes ->
                addAll(loadLatestDeviceEventsBefore(beginMillis, eventTypes))
            }
            addAll(seed.postureEvidence)
            // Like the full read, posture evidence starts at the epoch.
            addAll(
                loadDeviceEvents(
                    boundary.coerceAtLeast(0L),
                    beginMillis,
                    StoredUsageEventTypes.postureEvidence,
                ),
            )
            addAll(seed.activity)
            addAll(loadActivityEventsBetween(boundary, beginMillis, StoredUsageEventTypes.activity))
        }
        return seeds.distinctBy(UsageEventEntity::eventKey) +
            loadDeviceEvents(beginMillis, endMillis, StoredUsageEventTypes.all)
    }

    private suspend fun loadOrBuildAnalysisSeed(
        boundaryMillis: Long,
        collectionGapStarts: List<Long>,
    ): AnalysisSeedRows {
        fun lastGapBefore(boundary: Long): Long? =
            collectionGapStarts.asSequence().filter { it < boundary }.maxOrNull()

        val base = loadAnalysisSeedSnapshotsAtOrBefore(
            boundaryMillis = boundaryMillis,
            compactionVersion = AnalysisSeedCompactor.VERSION,
        ).firstOrNull { snapshot ->
            snapshot.lastCollectionGapStartMillis == lastGapBefore(snapshot.boundaryMillis)
        }
        val baseRows = base?.let { loadAnalysisSeedSnapshotRows(it.boundaryMillis) }
        if (base != null && base.boundaryMillis == boundaryMillis) {
            return requireNotNull(baseRows)
        }
        val postureEvidence = if (base == null) {
            loadDeviceEvents(0L, boundaryMillis, StoredUsageEventTypes.postureEvidence)
        } else {
            requireNotNull(baseRows).postureEvidence + loadDeviceEvents(
                base.boundaryMillis.coerceAtLeast(0L),
                boundaryMillis,
                StoredUsageEventTypes.postureEvidence,
            )
        }
        val activity = if (base == null) {
            loadActivityEventsBefore(boundaryMillis, StoredUsageEventTypes.activity)
        } else {
            requireNotNull(baseRows).activity + loadActivityEventsBetween(
                base.boundaryMillis,
                boundaryMillis,
                StoredUsageEventTypes.activity,
            )
        }
        val compacted = AnalysisSeedCompactor.compact(
            postureEvidence = postureEvidence,
            activity = activity,
            collectionGapStarts = collectionGapStarts,
            boundaryMillis = boundaryMillis,
        )
        persistAnalysisSeedSnapshot(
            snapshot = AnalysisSeedSnapshotEntity(
                boundaryMillis = boundaryMillis,
                lastCollectionGapStartMillis = lastGapBefore(boundaryMillis),
                compactionVersion = AnalysisSeedCompactor.VERSION,
            ),
            eventKeys = compacted.eventKeys,
        )
        return compacted
    }

    private suspend fun loadAnalysisSeedSnapshotRows(boundaryMillis: Long): AnalysisSeedRows =
        AnalysisSeedRows(
            postureEvidence = loadAnalysisSeedSnapshotEvents(
                boundaryMillis,
                StoredUsageEventTypes.postureEvidence,
            ),
            activity = loadAnalysisSeedSnapshotEvents(
                boundaryMillis,
                StoredUsageEventTypes.activity,
            ),
        )

    /**
     * Stores a seed for later loads, inside the caller's transaction.
     *
     * Errors propagate. Room runs every generated write as a nested transaction, and under
     * SupportSQLite a failed nested transaction marks the enclosing one as failed, so catching
     * the error here would let the caller continue and then silently roll back its own writes.
     * Propagating rolls the whole load back explicitly and reports the failure.
     *
     * Each step also leaves only states that read correctly, should a step fail without a
     * rollback: a metadata row is removed before its event rows and written after them, so no
     * snapshot is ever readable without all of its rows.
     *
     * Deliberate trade-off: the seed is optional, yet a failure to store it fails the load.
     * - Full atomic rollback (chosen): the cache update and its source reads commit or roll back
     *   together, and the caller reports the error and retries on its next refresh. The cost is
     *   that a rare storage failure, such as a full disk, fails an analysis that could have
     *   succeeded without the cache.
     * - A split transaction (rejected): writing the seed in its own transaction after the read
     *   would need the read to run outside the caller's transaction, which
     *   [DailySummaryRepository] and [StoredAnalysisLoader] use to keep the daily cache and the
     *   displayed analysis consistent. The separate write could also see events changed after the
     *   read and would have to revalidate them.
     * - Catching the error inside the transaction (rejected): it silently rolls the caller back,
     *   as described above.
     */
    private suspend fun persistAnalysisSeedSnapshot(
        snapshot: AnalysisSeedSnapshotEntity,
        eventKeys: List<String>,
    ) {
        // Pruning keeps the newest boundaries, so an older one would be deleted at once.
        if (
            countAnalysisSeedSnapshotsAfter(snapshot.boundaryMillis) >=
            MAX_ANALYSIS_SEED_SNAPSHOTS
        ) {
            return
        }
        deleteAnalysisSeedSnapshot(snapshot.boundaryMillis)
        deleteAnalysisSeedSnapshotEvents(snapshot.boundaryMillis)
        insertAnalysisSeedSnapshotEvents(
            eventKeys.distinct().map { eventKey ->
                AnalysisSeedSnapshotEventEntity(snapshot.boundaryMillis, eventKey)
            },
        )
        upsertAnalysisSeedSnapshot(snapshot)
        deleteAnalysisSeedSnapshotsBeyondNewest(MAX_ANALYSIS_SEED_SNAPSHOTS)
        deleteOrphanAnalysisSeedSnapshotEvents()
    }

    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis >= :beginMillis AND timestamp_millis < :endMillis
            AND raw_event_type IN (:rawEventTypes)
            AND package_name IS NOT NULL
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadActivityEventsBetween(
        beginMillis: Long,
        endMillis: Long,
        rawEventTypes: List<Int>,
    ): List<UsageEventEntity>

    @Query(
        "SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name IN ('" +
            AnalysisSeedSnapshotTriggers.INSERT + "', '" +
            AnalysisSeedSnapshotTriggers.UPDATE + "', '" +
            AnalysisSeedSnapshotTriggers.DELETE + "')",
    )
    suspend fun countAnalysisSeedSnapshotTriggers(): Int

    @Query(
        "SELECT revision FROM usage_event_revision WHERE singleton_id = " +
            UsageEventRevisionEntity.SINGLETON_ID,
    )
    suspend fun loadUsageEventRevision(): Long?

    @Query("SELECT COUNT(*) FROM analysis_seed_snapshots WHERE boundary_millis > :boundaryMillis")
    suspend fun countAnalysisSeedSnapshotsAfter(boundaryMillis: Long): Int

    @Query("DELETE FROM analysis_seed_snapshots WHERE boundary_millis = :boundaryMillis")
    suspend fun deleteAnalysisSeedSnapshot(boundaryMillis: Long)

    @Query(
        """
        SELECT * FROM analysis_seed_snapshots
        WHERE boundary_millis <= :boundaryMillis AND compaction_version = :compactionVersion
        ORDER BY boundary_millis DESC
        """,
    )
    suspend fun loadAnalysisSeedSnapshotsAtOrBefore(
        boundaryMillis: Long,
        compactionVersion: Int,
    ): List<AnalysisSeedSnapshotEntity>

    @Query(
        """
        SELECT usage_events.* FROM usage_events
        INNER JOIN analysis_seed_snapshot_events AS seed
            ON seed.event_key = usage_events.event_key
        WHERE seed.boundary_millis = :boundaryMillis
            AND usage_events.raw_event_type IN (:rawEventTypes)
        ORDER BY usage_events.timestamp_millis ASC,
            usage_events.sequence_at_timestamp ASC,
            usage_events.event_key ASC
        """,
    )
    suspend fun loadAnalysisSeedSnapshotEvents(
        boundaryMillis: Long,
        rawEventTypes: List<Int>,
    ): List<UsageEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnalysisSeedSnapshot(snapshot: AnalysisSeedSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysisSeedSnapshotEvents(events: List<AnalysisSeedSnapshotEventEntity>)

    @Query("DELETE FROM analysis_seed_snapshot_events WHERE boundary_millis = :boundaryMillis")
    suspend fun deleteAnalysisSeedSnapshotEvents(boundaryMillis: Long)

    @Query(
        """
        DELETE FROM analysis_seed_snapshot_events WHERE NOT EXISTS (
            SELECT 1 FROM analysis_seed_snapshots AS snapshot
            WHERE snapshot.boundary_millis = analysis_seed_snapshot_events.boundary_millis
        )
        """,
    )
    suspend fun deleteOrphanAnalysisSeedSnapshotEvents()

    @Query(
        """
        DELETE FROM analysis_seed_snapshots WHERE boundary_millis NOT IN (
            SELECT boundary_millis FROM analysis_seed_snapshots
            ORDER BY boundary_millis DESC LIMIT :keep
        )
        """,
    )
    suspend fun deleteAnalysisSeedSnapshotsBeyondNewest(keep: Int)

    @Query("SELECT MIN(timestamp_millis) FROM usage_events")
    suspend fun earliestEventTimestamp(): Long?

    /**
     * When a device with Android 10 starts for the first time, Android itself records a shutdown in
     * January 1970. Android 10 is the oldest supported version and came out in September 2019, so
     * nothing before 2019 (1546300800000) was really recorded.
     */
    @Query(
        """
        SELECT MIN(timestamp_millis) FROM usage_events
        WHERE raw_event_type IN (:rawEventTypes)
            AND timestamp_millis >= 1546300800000
        """,
    )
    suspend fun earliestDeviceEventTimestamp(rawEventTypes: List<Int>): Long?

    @Query(
        "SELECT * FROM usage_sync_state WHERE singleton_id = " +
            UsageSyncStateEntity.SINGLETON_ID,
    )
    suspend fun loadSyncState(): UsageSyncStateEntity?

    @Query(
        "SELECT * FROM usage_sync_state WHERE singleton_id = " +
            UsageSyncStateEntity.SINGLETON_ID,
    )
    fun observeSyncState(): Flow<UsageSyncStateEntity?>

    @Query("SELECT COUNT(*) FROM sync_history")
    fun observeSyncHistoryRevision(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(events: List<UsageEventEntity>): List<Long>

    @Query(
        """
        SELECT * FROM usage_events
        WHERE timestamp_millis IN (:timestamps)
        ORDER BY timestamp_millis ASC, sequence_at_timestamp ASC, event_key ASC
        """,
    )
    suspend fun loadEventsAtTimestamps(timestamps: List<Long>): List<UsageEventEntity>

    @Update
    suspend fun updateEvents(events: List<UsageEventEntity>): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncState(state: UsageSyncStateEntity)

    @Insert
    suspend fun insertSyncHistory(attempt: SyncHistoryEntity): Long

    @Query(
        """
        SELECT * FROM sync_history
        WHERE attempted_at_millis >= :beginMillis AND attempted_at_millis < :endMillis
        ORDER BY attempted_at_millis ASC, id ASC
        """,
    )
    suspend fun loadSyncHistory(beginMillis: Long, endMillis: Long): List<SyncHistoryEntity>

    @Query(
        """
        SELECT * FROM sync_history
        WHERE device_state_observed_at_millis >= :beginMillis
            AND device_state_observed_at_millis < :endMillis
            AND status = 'SUCCESS'
            AND screen_interactive IS NOT NULL
            AND keyguard_hidden IS NOT NULL
        ORDER BY device_state_observed_at_millis ASC, id ASC
        """,
    )
    suspend fun loadDeviceStateCheckpoints(
        beginMillis: Long,
        endMillis: Long,
    ): List<SyncHistoryEntity>

    @Query(
        """
        SELECT * FROM sync_history
        WHERE device_state_observed_at_millis < :endMillis
            AND status = 'SUCCESS'
            AND screen_interactive IS NOT NULL
            AND keyguard_hidden IS NOT NULL
        ORDER BY device_state_observed_at_millis DESC, id DESC
        LIMIT 1
        """,
    )
    suspend fun loadLatestDeviceStateCheckpointBefore(endMillis: Long): SyncHistoryEntity?

    @Transaction
    suspend fun loadDeviceStateCheckpointsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
    ): List<SyncHistoryEntity> = buildList {
        loadLatestDeviceStateCheckpointBefore(beginMillis)?.let(::add)
        addAll(loadDeviceStateCheckpoints(beginMillis, endMillis))
    }

    @Query(
        """
        SELECT MIN(device_state_observed_at_millis) FROM sync_history
        WHERE status = 'SUCCESS'
            AND screen_interactive IS NOT NULL
            AND keyguard_hidden IS NOT NULL
        """,
    )
    suspend fun earliestDeviceStateCheckpointTimestamp(): Long?

    @Query(
        """
        SELECT MAX(id) FROM sync_history
        WHERE status = 'SUCCESS' AND query_end_millis <= :syncedThroughMillis
        """,
    )
    suspend fun latestSuccessfulSyncHistoryIdThrough(syncedThroughMillis: Long): Long?

    @Query(
        """
        SELECT MIN(query_begin_millis) FROM sync_history
        WHERE status = 'SUCCESS'
            AND id > :afterHistoryId
            AND id <= :throughHistoryId
            AND query_end_millis <= :syncedThroughMillis
            AND query_begin_millis < :syncedThroughMillis
        """,
    )
    suspend fun earliestSuccessfulSyncQueryBeginAfter(
        afterHistoryId: Long,
        throughHistoryId: Long,
        syncedThroughMillis: Long,
    ): Long?

    @Transaction
    suspend fun persistSuccessfulSync(
        events: List<UsageEventEntity>,
        state: UsageSyncStateEntity,
        attempt: SyncHistoryEntity,
    ): Int {
        val insertResults = insertEvents(events)
        val insertedEvents = events.zip(insertResults)
            .filter { (_, result) -> result != -1L }
            .map { (event, _) -> event }
        val insertedCount = insertedEvents.size
        if (insertedEvents.isNotEmpty()) {
            // A recovered occurrence must not keep a new query's compact sequence beside
            // retained legacy rows whose sequence came from a differently filtered query.
            val insertedKeys = insertedEvents.mapTo(mutableSetOf(), UsageEventEntity::eventKey)
            val insertedTimestamps = insertedEvents
                .map(UsageEventEntity::timestampMillis)
                .distinct()
            val storedAtAffectedTimestamps = insertedTimestamps
                .chunked(EVENT_TIMESTAMP_QUERY_BATCH_SIZE)
                .flatMap { timestamps -> loadEventsAtTimestamps(timestamps) }
            val incomingByTimestamp = events.groupBy(UsageEventEntity::timestampMillis)
            val reconciledEvents = storedAtAffectedTimestamps
                .groupBy(UsageEventEntity::timestampMillis)
                .flatMap { (timestampMillis, stored) ->
                    val retained = stored.filterNot { it.eventKey in insertedKeys }
                    if (retained.isEmpty()) {
                        emptyList()
                    } else {
                        reconcileUsageEventOrder(
                            retained = retained,
                            incoming = incomingByTimestamp[timestampMillis].orEmpty(),
                        )
                    }
                }
            if (reconciledEvents.isNotEmpty()) updateEvents(reconciledEvents)
        }
        upsertSyncState(state.copy(lastInsertedEventCount = insertedCount))
        insertSyncHistory(attempt.copy(insertedEventCount = insertedCount))
        return insertedCount
    }
}

@Dao
interface PostureCheckpointDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(checkpoint: PostureCheckpointEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(checkpoints: List<PostureCheckpointEntity>): List<Long>

    @Query(
        """
        SELECT * FROM posture_checkpoints
        WHERE timestamp_millis >= :beginMillis AND timestamp_millis < :endMillis
        ORDER BY timestamp_millis ASC, checkpoint_key ASC
        """,
    )
    suspend fun load(beginMillis: Long, endMillis: Long): List<PostureCheckpointEntity>

    @Transaction
    suspend fun loadForAnalysis(
        beginMillis: Long,
        endMillis: Long,
    ): List<PostureCheckpointEntity> = buildList {
        latestBefore(beginMillis)?.let(::add)
        addAll(load(beginMillis, endMillis))
    }

    @Query(
        """
        SELECT * FROM posture_checkpoints
        WHERE timestamp_millis < :endMillis
        ORDER BY timestamp_millis DESC, checkpoint_key DESC
        LIMIT 1
        """,
    )
    suspend fun latestBefore(endMillis: Long): PostureCheckpointEntity?

    @Query(
        """
        SELECT * FROM posture_checkpoints
        WHERE source = :source
        ORDER BY timestamp_millis DESC
        LIMIT 1
        """,
    )
    suspend fun latest(source: String): PostureCheckpointEntity?

    @Query("SELECT COUNT(*) FROM posture_checkpoints")
    fun observeRevision(): Flow<Long>

    @Query("SELECT MIN(timestamp_millis) FROM posture_checkpoints")
    suspend fun earliestTimestamp(): Long?

    @Query("SELECT MAX(timestamp_millis) FROM posture_checkpoints")
    suspend fun latestTimestamp(): Long?
}

@Dao
interface DailyPostureSummaryDao {
    @Query(
        """
        SELECT * FROM daily_posture_summary
        WHERE day_start_millis < :endMillis AND day_end_millis > :beginMillis
        ORDER BY day_start_millis ASC
        """,
    )
    suspend fun load(beginMillis: Long, endMillis: Long): List<DailyPostureSummaryEntity>

    @Query("SELECT * FROM daily_posture_summary ORDER BY day_start_millis ASC")
    suspend fun loadAll(): List<DailyPostureSummaryEntity>

    @Query(
        """
        SELECT
            package_name,
            SUM(cover_millis) AS cover_millis,
            SUM(inner_millis) AS inner_millis,
            SUM(excluded_millis) AS excluded_millis
        FROM daily_app_usage_summary
        WHERE day_start_millis < :endMillis AND day_end_millis > :beginMillis
        GROUP BY package_name
        HAVING SUM(cover_millis) + SUM(inner_millis) + SUM(excluded_millis) > 0
        ORDER BY SUM(cover_millis) + SUM(inner_millis) DESC,
            SUM(cover_millis) + SUM(inner_millis) + SUM(excluded_millis) DESC,
            package_name ASC
        """,
    )
    suspend fun loadAggregatedAppUsage(
        beginMillis: Long,
        endMillis: Long,
    ): List<AggregatedAppUsage>

    @Query(
        """
        SELECT * FROM inner_display_sessions
        WHERE opened_at_millis >= :beginMillis
            AND closed_at_millis IS NOT NULL
            AND closed_at_millis < :endMillis
        ORDER BY opened_at_millis ASC, opened_sequence_at_timestamp ASC
        """,
    )
    suspend fun loadCompleteInnerSessions(
        beginMillis: Long,
        endMillis: Long,
    ): List<InnerDisplaySessionEntity>

    @Query(
        """
        SELECT app_usage.* FROM inner_display_session_app_usage AS app_usage
        INNER JOIN inner_display_sessions AS session
            ON session.opened_at_millis = app_usage.opened_at_millis
            AND session.opened_sequence_at_timestamp = app_usage.opened_sequence_at_timestamp
        WHERE session.opened_at_millis >= :beginMillis
            AND session.closed_at_millis IS NOT NULL
            AND session.closed_at_millis < :endMillis
        ORDER BY session.opened_at_millis ASC,
            session.opened_sequence_at_timestamp ASC,
            app_usage.package_name ASC
        """,
    )
    suspend fun loadCompleteInnerSessionAppUsages(
        beginMillis: Long,
        endMillis: Long,
    ): List<InnerDisplaySessionAppUsageEntity>

    @Query(
        """
        SELECT MIN(opened_at_millis) FROM inner_display_sessions
        WHERE closed_at_millis IS NULL OR closed_at_millis >= :beginMillis
        """,
    )
    suspend fun earliestInnerSessionStartOverlapping(beginMillis: Long): Long?

    @Query(
        "SELECT * FROM daily_summary_state WHERE singleton_id = " +
            DailySummaryStateEntity.SINGLETON_ID,
    )
    suspend fun loadState(): DailySummaryStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(summaries: List<DailyPostureSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAppUsage(summaries: List<DailyAppUsageSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInnerSessions(sessions: List<InnerDisplaySessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllInnerSessionAppUsages(
        appUsages: List<InnerDisplaySessionAppUsageEntity>,
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: DailySummaryStateEntity)

    @Query("DELETE FROM daily_posture_summary")
    suspend fun deleteAll()

    @Query("DELETE FROM daily_app_usage_summary")
    suspend fun deleteAllAppUsage()

    @Query("DELETE FROM inner_display_sessions")
    suspend fun deleteAllInnerSessions()

    @Query("DELETE FROM inner_display_session_app_usage")
    suspend fun deleteAllInnerSessionAppUsages()

    @Query("DELETE FROM daily_posture_summary WHERE day_start_millis >= :beginMillis")
    suspend fun deleteFrom(beginMillis: Long)

    @Query("DELETE FROM daily_app_usage_summary WHERE day_start_millis >= :beginMillis")
    suspend fun deleteAppUsageFrom(beginMillis: Long)

    @Query("DELETE FROM inner_display_sessions WHERE opened_at_millis >= :beginMillis")
    suspend fun deleteInnerSessionsFrom(beginMillis: Long)

    @Query(
        "DELETE FROM inner_display_session_app_usage WHERE opened_at_millis >= :beginMillis",
    )
    suspend fun deleteInnerSessionAppUsagesFrom(beginMillis: Long)

    @Transaction
    suspend fun replaceAll(
        summaries: List<DailyPostureSummaryEntity>,
        appUsage: List<DailyAppUsageSummaryEntity>,
        innerSessions: List<InnerDisplaySessionEntity>,
        innerSessionAppUsages: List<InnerDisplaySessionAppUsageEntity>,
        state: DailySummaryStateEntity,
    ) {
        deleteAll()
        deleteAllAppUsage()
        deleteAllInnerSessionAppUsages()
        deleteAllInnerSessions()
        insertAll(summaries)
        insertAllAppUsage(appUsage)
        insertAllInnerSessions(innerSessions)
        insertAllInnerSessionAppUsages(innerSessionAppUsages)
        upsertState(state)
    }

    @Transaction
    suspend fun replaceAll(
        summaries: List<DailyPostureSummaryEntity>,
        appUsage: List<DailyAppUsageSummaryEntity>,
        innerSessions: List<InnerDisplaySessionEntity>,
        state: DailySummaryStateEntity,
    ) = replaceAll(
        summaries = summaries,
        appUsage = appUsage,
        innerSessions = innerSessions,
        innerSessionAppUsages = emptyList(),
        state = state,
    )

    @Transaction
    suspend fun replaceFrom(
        beginMillis: Long,
        summaries: List<DailyPostureSummaryEntity>,
        appUsage: List<DailyAppUsageSummaryEntity>,
        innerSessions: List<InnerDisplaySessionEntity>,
        innerSessionAppUsages: List<InnerDisplaySessionAppUsageEntity>,
        state: DailySummaryStateEntity,
    ) {
        deleteFrom(beginMillis)
        deleteAppUsageFrom(beginMillis)
        deleteInnerSessionAppUsagesFrom(beginMillis)
        deleteInnerSessionsFrom(beginMillis)
        insertAll(summaries)
        insertAllAppUsage(appUsage)
        insertAllInnerSessions(innerSessions)
        insertAllInnerSessionAppUsages(innerSessionAppUsages)
        upsertState(state)
    }

    @Transaction
    suspend fun replaceFrom(
        beginMillis: Long,
        summaries: List<DailyPostureSummaryEntity>,
        appUsage: List<DailyAppUsageSummaryEntity>,
        innerSessions: List<InnerDisplaySessionEntity>,
        state: DailySummaryStateEntity,
    ) = replaceFrom(
        beginMillis = beginMillis,
        summaries = summaries,
        appUsage = appUsage,
        innerSessions = innerSessions,
        innerSessionAppUsages = emptyList(),
        state = state,
    )
}

@Database(
    entities = [
        UsageEventEntity::class,
        UsageSyncStateEntity::class,
        PostureCheckpointEntity::class,
        DailyPostureSummaryEntity::class,
        DailyAppUsageSummaryEntity::class,
        InnerDisplaySessionEntity::class,
        InnerDisplaySessionAppUsageEntity::class,
        DailySummaryStateEntity::class,
        SyncHistoryEntity::class,
        AnalysisSeedSnapshotEntity::class,
        AnalysisSeedSnapshotEventEntity::class,
        UsageEventRevisionEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class FoldlyticsDatabase : RoomDatabase() {
    abstract fun usageEventDao(): UsageEventDao

    abstract fun postureCheckpointDao(): PostureCheckpointDao

    abstract fun dailyPostureSummaryDao(): DailyPostureSummaryDao

    companion object {
        @Volatile
        private var instance: FoldlyticsDatabase? = null

        fun getInstance(context: Context): FoldlyticsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FoldlyticsDatabase::class.java,
                    "foldlytics.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                    )
                    .addCallback(AnalysisSeedSnapshotTriggers.callback)
                    .build()
                    .also { instance = it }
            }
    }
}

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    private val placeholders = StoredUsageEventTypes.all
        .joinToString(separator = ",") { "?" }
    private val bindArgs: Array<out Any?> = StoredUsageEventTypes.all
        .map { it.toLong() }
        .toTypedArray()

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "DELETE FROM usage_events WHERE raw_event_type NOT IN ($placeholders)",
            bindArgs,
        )
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sync_history ADD COLUMN device_state_observed_at_millis INTEGER")
        db.execSQL("ALTER TABLE sync_history ADD COLUMN screen_interactive INTEGER")
        db.execSQL("ALTER TABLE sync_history ADD COLUMN keyguard_hidden INTEGER")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS " +
                "index_sync_history_device_state_observed_at_millis " +
                "ON sync_history (device_state_observed_at_millis)",
        )
    }
}

internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `inner_display_sessions` (
                `opened_at_millis` INTEGER NOT NULL,
                `opened_sequence_at_timestamp` INTEGER NOT NULL,
                `closed_at_millis` INTEGER,
                `inner_active_millis` INTEGER NOT NULL,
                PRIMARY KEY(`opened_at_millis`, `opened_sequence_at_timestamp`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_inner_display_sessions_closed_at_millis` " +
                "ON `inner_display_sessions` (`closed_at_millis`)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `inner_display_session_app_usage` (
                `opened_at_millis` INTEGER NOT NULL,
                `opened_sequence_at_timestamp` INTEGER NOT NULL,
                `package_name` TEXT NOT NULL,
                `inner_active_millis` INTEGER NOT NULL,
                PRIMARY KEY(`opened_at_millis`, `opened_sequence_at_timestamp`, `package_name`),
                FOREIGN KEY(`opened_at_millis`, `opened_sequence_at_timestamp`)
                    REFERENCES `inner_display_sessions`(`opened_at_millis`, `opened_sequence_at_timestamp`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS " +
                "`index_inner_display_session_app_usage_opened_at_millis_opened_sequence_at_timestamp` " +
                "ON `inner_display_session_app_usage` " +
                "(`opened_at_millis`, `opened_sequence_at_timestamp`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_inner_display_session_app_usage_package_name` " +
                "ON `inner_display_session_app_usage` (`package_name`)",
        )
    }
}

internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE daily_summary_state " +
                "ADD COLUMN last_aggregated_sync_history_id INTEGER NOT NULL DEFAULT 0",
        )
    }
}

/**
 * Adds the analysis seed snapshots and the usage-event revision. Released builds stop at
 * version 5; version 6 changed shape only on this unreleased branch, so its schema (6.json) is
 * defined by this single migration, and no intermediate 6 is migrated.
 */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `analysis_seed_snapshots` (
                `boundary_millis` INTEGER NOT NULL,
                `last_collection_gap_start_millis` INTEGER,
                `compaction_version` INTEGER NOT NULL,
                PRIMARY KEY(`boundary_millis`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `analysis_seed_snapshot_events` (
                `boundary_millis` INTEGER NOT NULL,
                `event_key` TEXT NOT NULL,
                PRIMARY KEY(`boundary_millis`, `event_key`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `usage_event_revision` (
                `singleton_id` INTEGER NOT NULL,
                `revision` INTEGER NOT NULL,
                PRIMARY KEY(`singleton_id`)
            )
            """.trimIndent(),
        )
        AnalysisSeedSnapshotTriggers.create(db)
    }
}

/**
 * Drops every analyzer seed snapshot whose boundary follows a changed usage event, whichever code
 * path writes the event. Room does not model triggers, so they are installed on every open.
 */
object AnalysisSeedSnapshotTriggers {
    // Versioned names: change the version whenever a trigger body changes, so databases that
    // already hold the old body replace it on the next open.
    const val INSERT = "analysis_seed_snapshot_v3_usage_event_insert"
    const val UPDATE = "analysis_seed_snapshot_v3_usage_event_update"
    const val DELETE = "analysis_seed_snapshot_v3_usage_event_delete"
    internal const val NAME_PREFIX = "analysis_seed_snapshot_"

    internal val names = listOf(INSERT, UPDATE, DELETE)

    val callback: RoomDatabase.Callback = object : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            create(db)
        }
    }

    /** Our trigger names other than the current ones. The prefix is literal, not a pattern. */
    internal fun retiredNames(existingTriggerNames: List<String>): List<String> =
        existingTriggerNames.filter { it.startsWith(NAME_PREFIX) && it !in names }

    internal fun create(db: SupportSQLiteDatabase) {
        // LIKE would treat each underscore in the prefix as a wildcard, so match in Kotlin.
        val existing = db.query("SELECT name FROM sqlite_master WHERE type = 'trigger'")
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
        retiredNames(existing).forEach { name -> db.execSQL("DROP TRIGGER IF EXISTS `$name`") }
        db.execSQL(trigger(INSERT, "INSERT", "NEW.timestamp_millis"))
        db.execSQL(trigger(UPDATE, "UPDATE", "MIN(OLD.timestamp_millis, NEW.timestamp_millis)"))
        db.execSQL(trigger(DELETE, "DELETE", "OLD.timestamp_millis"))
    }

    // A row at timestamp t is part of the history before every boundary after t. Every change
    // also advances the usage-event revision. Its row is created without a conflict clause:
    // SQLite applies the outer statement's clause inside a trigger, so Room's UPDATE OR ABORT
    // would turn INSERT OR IGNORE into a failing insert. The guarded insert never conflicts,
    // and it recreates the row after clearAllTables.
    private fun trigger(name: String, operation: String, changedMillis: String): String =
        """
        CREATE TRIGGER IF NOT EXISTS `$name` AFTER $operation ON `usage_events`
        BEGIN
            DELETE FROM `analysis_seed_snapshot_events` WHERE `boundary_millis` > $changedMillis;
            DELETE FROM `analysis_seed_snapshots` WHERE `boundary_millis` > $changedMillis;
            INSERT INTO `usage_event_revision` (`singleton_id`, `revision`)
                SELECT ${UsageEventRevisionEntity.SINGLETON_ID}, 0
                WHERE NOT EXISTS (
                    SELECT 1 FROM `usage_event_revision`
                    WHERE `singleton_id` = ${UsageEventRevisionEntity.SINGLETON_ID}
                );
            UPDATE `usage_event_revision` SET `revision` = `revision` + 1
                WHERE `singleton_id` = ${UsageEventRevisionEntity.SINGLETON_ID};
        END
        """.trimIndent()
}

class RoomUsageEventStore(
    private val dao: UsageEventDao,
) : UsageEventStore {
    override suspend fun loadSyncState(): UsageSyncState? = dao.loadSyncState()?.toModel()

    override fun observeSyncState(): Flow<UsageSyncState?> =
        dao.observeSyncState().map { it?.toModel() }

    override fun observeSyncHistoryRevision(): Flow<Long> = dao.observeSyncHistoryRevision()

    override suspend fun persistSuccessfulSync(
        records: List<UsageRecord>,
        state: UsageSyncState,
        attempt: SyncAttempt,
    ): Int = dao.persistSuccessfulSync(
        events = records.toEntities(),
        state = state.toEntity(),
        attempt = attempt.toEntity(),
    )

    override suspend fun recordSyncAttempt(attempt: SyncAttempt) {
        dao.insertSyncHistory(attempt.toEntity())
    }

    override suspend fun loadRecordsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
    ): List<UsageRecord> =
        dao.loadUsageEventsForAnalysis(beginMillis, endMillis).map(UsageEventEntity::toModel)

    override suspend fun loadRecordsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
        collectionGapStarts: List<Long>,
    ): List<UsageRecord> =
        dao.loadBoundedUsageEventsForAnalysis(beginMillis, endMillis, collectionGapStarts)
            .map(UsageEventEntity::toModel)

    override suspend fun loadUsageEventRevision(): Long? =
        if (dao.countAnalysisSeedSnapshotTriggers() == AnalysisSeedSnapshotTriggers.names.size) {
            dao.loadUsageEventRevision() ?: 0L
        } else {
            // Without the triggers nothing advances the revision, so it proves nothing.
            null
        }

    override suspend fun loadPostureEvidenceBefore(endMillis: Long): List<UsageRecord> =
        dao.loadDeviceEvents(0L, endMillis, StoredUsageEventTypes.postureEvidence)
            .map(UsageEventEntity::toModel)

    override suspend fun loadSyncAttempts(
        beginMillis: Long,
        endMillis: Long,
    ): List<SyncAttempt> = dao.loadSyncHistory(beginMillis, endMillis).map(SyncHistoryEntity::toModel)

    override suspend fun loadDeviceStateCheckpointsForAnalysis(
        beginMillis: Long,
        endMillis: Long,
    ): List<DeviceStateCheckpoint> =
        dao.loadDeviceStateCheckpointsForAnalysis(beginMillis, endMillis)
            .mapNotNull(SyncHistoryEntity::toDeviceStateCheckpoint)
}

internal fun List<UsageRecord>.toEntities(): List<UsageEventEntity> {
    val occurrenceCounts = mutableMapOf<String, Int>()
    return map { record ->
        val legacyEventKey = record.legacyEventKey()
        val occurrence = occurrenceCounts.getOrDefault(legacyEventKey, 0)
        occurrenceCounts[legacyEventKey] = occurrence + 1
        record.toEntity(
            eventKey = if (occurrence == 0) {
                // Preserve the pre-v5 key for existing rows. Later keys count only identical
                // payloads, so unrelated events filtered from another query cannot shift them.
                legacyEventKey
            } else {
                stableKey(legacyEventKey, occurrence.toString())
            },
        )
    }
}

internal fun reconcileUsageEventOrder(
    retained: List<UsageEventEntity>,
    incoming: List<UsageEventEntity>,
): List<UsageEventEntity> {
    val timestamps = (retained.asSequence() + incoming.asSequence())
        .map(UsageEventEntity::timestampMillis)
        .distinct()
        .take(2)
        .toList()
    require(timestamps.size <= 1) { "Event order can only be reconciled within one timestamp" }

    val retainedOrder = retained
        .sortedWith(USAGE_EVENT_ORDER)
        .distinctBy(UsageEventEntity::eventKey)
    val incomingOrder = incoming
        .sortedWith(USAGE_EVENT_ORDER)
        .distinctBy(UsageEventEntity::eventKey)
    if (incomingOrder.isEmpty()) return retainedOrder

    val incomingIndexByKey = incomingOrder.withIndex().associate { (index, event) ->
        event.eventKey to index
    }
    val commonKeys = retainedOrder.mapNotNull { event ->
        event.eventKey.takeIf(incomingIndexByKey::containsKey)
    }
    val commonOrderMatches = commonKeys.zipWithNext().all { (first, second) ->
        requireNotNull(incomingIndexByKey[first]) < requireNotNull(incomingIndexByKey[second])
    }
    val merged = if (commonOrderMatches) {
        // Shared identities anchor the merge. Rows absent from a partial reread keep their
        // relative order, while the incoming order supplies recovered occurrences.
        buildList {
            var retainedIndex = 0
            var incomingIndex = 0
            commonKeys.forEach { commonKey ->
                while (retainedOrder[retainedIndex].eventKey != commonKey) {
                    add(retainedOrder[retainedIndex++])
                }
                while (incomingOrder[incomingIndex].eventKey != commonKey) {
                    add(incomingOrder[incomingIndex++])
                }
                retainedIndex += 1
                add(incomingOrder[incomingIndex++])
            }
            addAll(retainedOrder.subList(retainedIndex, retainedOrder.size))
            addAll(incomingOrder.subList(incomingIndex, incomingOrder.size))
        }
    } else {
        val incomingKeys = incomingIndexByKey.keys
        incomingOrder + retainedOrder.filterNot { it.eventKey in incomingKeys }
    }
    return merged.mapIndexed { sequenceAtTimestamp, event ->
        event.copy(sequenceAtTimestamp = sequenceAtTimestamp)
    }
}

internal fun UsageRecord.toEntity(): UsageEventEntity = toEntity(eventKey = legacyEventKey())

private fun UsageRecord.toEntity(eventKey: String): UsageEventEntity {
    val config = configuration
    return UsageEventEntity(
        eventKey = eventKey,
        timestampMillis = timestampMillis,
        sequenceAtTimestamp = sequenceAtTimestamp,
        rawEventType = rawEventType,
        packageName = packageName,
        className = className,
        hasConfiguration = config != null,
        screenWidthDp = config?.screenWidthDp,
        screenHeightDp = config?.screenHeightDp,
        smallestScreenWidthDp = config?.smallestScreenWidthDp,
        orientation = config?.orientation,
        densityDpi = config?.densityDpi,
    )
}

private fun UsageRecord.legacyEventKey(): String {
    val config = configuration
    return stableKey(
        timestampMillis.toString(),
        rawEventType.toString(),
        packageName,
        className,
        config?.screenWidthDp?.toString(),
        config?.screenHeightDp?.toString(),
        config?.smallestScreenWidthDp?.toString(),
        config?.orientation?.toString(),
        config?.densityDpi?.toString(),
    )
}

internal fun UsageEventEntity.toModel(): UsageRecord = UsageRecord(
    timestampMillis = timestampMillis,
    kind = rawEventType.toUsageEventKind(),
    packageName = packageName,
    className = className,
    configuration = if (hasConfiguration) {
        DisplayConfiguration(
            screenWidthDp = requireNotNull(screenWidthDp),
            screenHeightDp = requireNotNull(screenHeightDp),
            smallestScreenWidthDp = requireNotNull(smallestScreenWidthDp),
            orientation = requireNotNull(orientation),
            densityDpi = requireNotNull(densityDpi),
        )
    } else {
        null
    },
    rawEventType = rawEventType,
    sequenceAtTimestamp = sequenceAtTimestamp,
)

private fun UsageSyncState.toEntity(): UsageSyncStateEntity = UsageSyncStateEntity(
    lastSuccessfulEndMillis = lastSuccessfulEndMillis,
    lastSuccessfulAtMillis = lastSuccessfulAtMillis,
    lastQueryBeginMillis = lastQueryBeginMillis,
    lastInsertedEventCount = lastInsertedEventCount,
)

private fun UsageSyncStateEntity.toModel(): UsageSyncState = UsageSyncState(
    lastSuccessfulEndMillis = lastSuccessfulEndMillis,
    lastSuccessfulAtMillis = lastSuccessfulAtMillis,
    lastQueryBeginMillis = lastQueryBeginMillis,
    lastInsertedEventCount = lastInsertedEventCount,
)

internal fun SyncAttempt.toEntity(): SyncHistoryEntity = SyncHistoryEntity(
    attemptedAtMillis = attemptedAtMillis,
    queryBeginMillis = queryBeginMillis,
    queryEndMillis = queryEndMillis,
    status = status.name,
    readEventCount = readEventCount,
    insertedEventCount = insertedEventCount,
    deviceStateObservedAtMillis = deviceStateCheckpoint?.observedAtMillis,
    screenInteractive = deviceStateCheckpoint?.screenInteractive,
    keyguardHidden = deviceStateCheckpoint?.keyguardHidden,
)

internal fun SyncHistoryEntity.toModel(): SyncAttempt = SyncAttempt(
    attemptedAtMillis = attemptedAtMillis,
    queryBeginMillis = queryBeginMillis,
    queryEndMillis = queryEndMillis,
    status = runCatching { SyncAttemptStatus.valueOf(status) }
        .getOrDefault(SyncAttemptStatus.FAILED),
    readEventCount = readEventCount,
    insertedEventCount = insertedEventCount,
    deviceStateCheckpoint = toDeviceStateCheckpoint(),
)

internal fun SyncHistoryEntity.toDeviceStateCheckpoint(): DeviceStateCheckpoint? {
    val observedAtMillis = deviceStateObservedAtMillis ?: return null
    val interactive = screenInteractive ?: return null
    val hidden = keyguardHidden ?: return null
    return DeviceStateCheckpoint(
        observedAtMillis = observedAtMillis,
        screenInteractive = interactive,
        keyguardHidden = hidden,
    )
}

internal fun PostureCheckpoint.toEntity(): PostureCheckpointEntity = PostureCheckpointEntity(
    checkpointKey = stableKey(
        timestampMillis.toString(),
        configuration.screenWidthDp.toString(),
        configuration.screenHeightDp.toString(),
        configuration.smallestScreenWidthDp.toString(),
        configuration.orientation.toString(),
        configuration.densityDpi.toString(),
        source.name,
    ),
    timestampMillis = timestampMillis,
    screenWidthDp = configuration.screenWidthDp,
    screenHeightDp = configuration.screenHeightDp,
    smallestScreenWidthDp = configuration.smallestScreenWidthDp,
    orientation = configuration.orientation,
    densityDpi = configuration.densityDpi,
    source = source.name,
)

internal fun PostureCheckpointEntity.toModel(): PostureCheckpoint = PostureCheckpoint(
    timestampMillis = timestampMillis,
    configuration = DisplayConfiguration(
        screenWidthDp = screenWidthDp,
        screenHeightDp = screenHeightDp,
        smallestScreenWidthDp = smallestScreenWidthDp,
        orientation = orientation,
        densityDpi = densityDpi,
    ),
    source = PostureCheckpointSource.valueOf(source),
)

internal fun DailyPostureSummary.toEntity(): DailyPostureSummaryEntity =
    DailyPostureSummaryEntity(
        dayStartMillis = dayStartMillis,
        dayEndMillis = dayEndMillis,
        zoneId = zoneId,
        coverMillis = coverMillis,
        innerMillis = innerMillis,
        excludedMillis = excludedMillis,
        openedCount = openedCount,
        closedCount = closedCount,
        evidenceGapCount = evidenceGapCount,
    )

internal fun DailyPostureSummaryEntity.toModel(): DailyPostureSummary =
    DailyPostureSummary(
        dayStartMillis = dayStartMillis,
        dayEndMillis = dayEndMillis,
        zoneId = zoneId,
        coverMillis = coverMillis,
        innerMillis = innerMillis,
        excludedMillis = excludedMillis,
        openedCount = openedCount,
        closedCount = closedCount,
        evidenceGapCount = evidenceGapCount,
    )

internal fun DailyAppUsageSummary.toEntity(): DailyAppUsageSummaryEntity =
    DailyAppUsageSummaryEntity(
        dayStartMillis = dayStartMillis,
        dayEndMillis = dayEndMillis,
        zoneId = zoneId,
        packageName = packageName,
        coverMillis = coverMillis,
        innerMillis = innerMillis,
        excludedMillis = excludedMillis,
    )

internal fun InnerDisplaySession.toEntity(): InnerDisplaySessionEntity =
    InnerDisplaySessionEntity(
        openedAtMillis = openedAtMillis,
        openedSequenceAtTimestamp = openedSequenceAtTimestamp,
        closedAtMillis = closedAtMillis,
        innerActiveMillis = innerActiveMillis,
    )

internal fun InnerDisplaySession.toAppUsageEntities(): List<InnerDisplaySessionAppUsageEntity> =
    appUsageMillis.asSequence()
        .filter { (_, millis) -> millis > 0L }
        .map { (packageName, millis) ->
            InnerDisplaySessionAppUsageEntity(
                openedAtMillis = openedAtMillis,
                openedSequenceAtTimestamp = openedSequenceAtTimestamp,
                packageName = packageName,
                innerActiveMillis = millis,
            )
        }
        .toList()

internal fun InnerDisplaySessionEntity.toModel(
    appUsages: List<InnerDisplaySessionAppUsageEntity> = emptyList(),
): InnerDisplaySession =
    InnerDisplaySession(
        openedAtMillis = openedAtMillis,
        openedSequenceAtTimestamp = openedSequenceAtTimestamp,
        closedAtMillis = closedAtMillis,
        innerActiveMillis = innerActiveMillis,
        appUsageMillis = appUsages.associate { it.packageName to it.innerActiveMillis },
    )

private fun stableKey(vararg fields: String?): String {
    val canonical = buildString {
        fields.forEach { field ->
            if (field == null) {
                append("-1:")
            } else {
                append(field.length).append(':').append(field)
            }
        }
    }
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
}

private const val EVENT_TIMESTAMP_QUERY_BATCH_SIZE = 500

private const val MAX_ANALYSIS_SEED_SNAPSHOTS = 8

private val USAGE_EVENT_ORDER = compareBy<UsageEventEntity> { it.sequenceAtTimestamp }
    .thenBy(UsageEventEntity::eventKey)
