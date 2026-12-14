package io.github.dasomji.impulsemirror.ui.mirror

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasomji.impulsemirror.AppContainer
import io.github.dasomji.impulsemirror.data.ReachEntity
import io.github.dasomji.impulsemirror.data.TargetEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JournalState(val target: TargetEntity? = null, val entries: List<ReachEntity> = emptyList(), val loaded: Boolean = false)

/** Every worded reach for one app, newest first (iOS `JournalView`). Clearing removes the words, never the reach itself. */
class JournalViewModel(private val container: AppContainer, targetId: Long) : ViewModel() {
    val state: StateFlow<JournalState> = combine(
        container.db.targets().observe(targetId),
        container.db.reaches().observeForTarget(targetId)
    ) { target, all ->
        JournalState(target, all.filter { !it.reflection.isNullOrBlank() }.sortedByDescending { it.atMillis }, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalState())

    fun clear(entry: ReachEntity) = viewModelScope.launch { container.db.reaches().setReflection(entry.id, null, null) }

    fun restore(entry: ReachEntity) = viewModelScope.launch {
        container.db.reaches().setReflection(entry.id, entry.reflection, entry.inputMethod)
    }
}
