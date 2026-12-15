package io.github.dasomji.impulsemirror.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.domain.ReachLike
import io.github.dasomji.impulsemirror.domain.Website
import java.time.Instant

/**
 * A tracked app or website (iOS `Target` and `WebTarget`). An app is identified by its package name, a website by
 * its [Website.key], in the same unique column. Removal never deletes the row:
 * `isTracked = false` keeps the history and lets re-tracking resume it.
 */
@Entity(tableName = "targets", indices = [Index(value = ["packageName"], unique = true)])
data class TargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val displayName: String,
    val isTracked: Boolean = true,
    val sortOrder: Int = 0,
    /** Epoch millis when tracking first started; survives untrack/re-track. */
    val trackedSince: Long,
    /** Raw [MirrorStyle]; null reads as the default. */
    val style: String? = null
) {
    val mirrorStyle: MirrorStyle get() = MirrorStyle.from(style)

    /** The tracked domain when this is a website; null for an app. */
    val site: String? get() = Website.domain(packageName)
}

/** One distinct attempt to use a tracked app, bounded by the cooldown window (iOS `Reach`). */
@Entity(
    tableName = "reaches",
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("targetId"), Index("atMillis")]
)
data class ReachEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Stable identity for the export. */
    val uuid: String,
    override val targetId: Long?,
    @ColumnInfo(name = "atMillis") val atMillis: Long,
    override val surface: String,
    /** false = slid through while paused or counted silently. */
    val intercepted: Boolean,
    /** The user's words; null = skipped. */
    val reflection: String? = null,
    val inputMethod: String? = null
) : ReachLike {
    override val at: Instant get() = Instant.ofEpochMilli(atMillis)
}

/** When an app was under observation (iOS `TrackingPeriod`): opened on track, closed on removal. */
@Entity(
    tableName = "tracking_periods",
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("targetId")]
)
data class TrackingPeriodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetId: Long,
    val startMillis: Long,
    val endMillis: Long? = null
)
