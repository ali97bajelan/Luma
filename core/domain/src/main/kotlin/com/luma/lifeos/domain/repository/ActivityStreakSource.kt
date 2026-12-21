package com.luma.lifeos.domain.repository

import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Creation and completion instants for activity that still exists in local storage. */
interface ActivityStreakSource {
    fun observeActivityInstants(): Flow<List<Instant>>
}
