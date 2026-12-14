package io.github.dasomji.impulsemirror.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

internal val zone: ZoneId = ZoneId.of("Europe/Berlin")

internal fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0): Instant = LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant()

internal fun day(y: Int, m: Int, d: Int): LocalDate = LocalDate.of(y, m, d)

internal data class R(
    override val at: Instant,
    override val surface: String = Surface.AppOpen.raw,
    override val targetId: Long? = 1
) : ReachLike
