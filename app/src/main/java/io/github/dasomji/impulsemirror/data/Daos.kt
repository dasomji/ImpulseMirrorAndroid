package io.github.dasomji.impulsemirror.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM targets WHERE isTracked = 1 ORDER BY sortOrder, id")
    fun observeTracked(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM targets ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM targets WHERE id = :id")
    fun observe(id: Long): Flow<TargetEntity?>

    @Query("SELECT * FROM targets WHERE id = :id")
    suspend fun get(id: Long): TargetEntity?

    @Query("SELECT * FROM targets WHERE packageName = :packageName")
    suspend fun byPackage(packageName: String): TargetEntity?

    @Query("SELECT * FROM targets")
    suspend fun all(): List<TargetEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM targets")
    suspend fun maxSortOrder(): Int

    @Insert
    suspend fun insert(target: TargetEntity): Long

    @Update
    suspend fun update(target: TargetEntity)

    @Insert
    suspend fun insertPeriod(period: TrackingPeriodEntity): Long

    @Query("SELECT * FROM tracking_periods WHERE targetId = :targetId AND endMillis IS NULL LIMIT 1")
    suspend fun openPeriod(targetId: Long): TrackingPeriodEntity?

    @Query("UPDATE tracking_periods SET endMillis = :end WHERE targetId = :targetId AND endMillis IS NULL")
    suspend fun closePeriods(targetId: Long, end: Long)

    @Query("SELECT * FROM tracking_periods")
    suspend fun allPeriods(): List<TrackingPeriodEntity>

    @Query("SELECT * FROM tracking_periods WHERE targetId = :targetId ORDER BY startMillis")
    fun observePeriods(targetId: Long): Flow<List<TrackingPeriodEntity>>

    /** Starts or resumes tracking; idempotent for the observation window. */
    @Transaction
    suspend fun track(packageName: String, displayName: String, now: Long): Long {
        val existing = byPackage(packageName)
        val id = if (existing == null) {
            insert(TargetEntity(packageName = packageName, displayName = displayName, sortOrder = maxSortOrder() + 1, trackedSince = now))
        } else {
            update(
                existing.copy(
                    isTracked = true,
                    displayName = displayName,
                    sortOrder = if (existing.isTracked) {
                        existing.sortOrder
                    } else {
                        maxSortOrder() +
                            1
                    }
                )
            )
            existing.id
        }
        if (openPeriod(id) == null) insertPeriod(TrackingPeriodEntity(targetId = id, startMillis = now))
        return id
    }

    /** Stops tracking but keeps the row and its history (tombstone). */
    @Transaction
    suspend fun untrack(id: Long, now: Long) {
        val existing = get(id) ?: return
        update(existing.copy(isTracked = false))
        closePeriods(id, now)
    }
}

@Dao
interface ReachDao {
    @Insert
    suspend fun insert(reach: ReachEntity): Long

    @Query("UPDATE reaches SET reflection = :reflection, inputMethod = :inputMethod WHERE id = :id")
    suspend fun setReflection(id: Long, reflection: String?, inputMethod: String?)

    @Query("UPDATE reaches SET intercepted = :intercepted WHERE id = :id")
    suspend fun setIntercepted(id: Long, intercepted: Boolean)

    @Query("SELECT * FROM reaches WHERE id = :id")
    suspend fun get(id: Long): ReachEntity?

    @Query("SELECT * FROM reaches WHERE atMillis >= :from AND atMillis < :to ORDER BY atMillis")
    fun observeBetween(from: Long, to: Long): Flow<List<ReachEntity>>

    @Query("SELECT * FROM reaches WHERE targetId = :targetId ORDER BY atMillis DESC")
    fun observeForTarget(targetId: Long): Flow<List<ReachEntity>>

    @Query("SELECT MIN(atMillis) FROM reaches WHERE surface NOT IN ('manual', 'closeIntent')")
    fun observeEarliest(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM reaches WHERE targetId = :targetId AND atMillis >= :from AND surface NOT IN ('manual', 'closeIntent')")
    suspend fun countSince(targetId: Long, from: Long): Int

    @Query("SELECT * FROM reaches WHERE reflection IS NOT NULL AND reflection != '' ORDER BY atMillis DESC")
    fun observeWithWords(): Flow<List<ReachEntity>>

    @Query("SELECT * FROM reaches ORDER BY atMillis")
    suspend fun all(): List<ReachEntity>

    @Query("DELETE FROM reaches WHERE id = :id")
    suspend fun delete(id: Long)
}
