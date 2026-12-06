// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.whatsnew.ui.changelog

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import app.campfire.core.coroutines.LoadState
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

@Stable
data class ChangelogUiState(
  val currentVersion: String,
  val changeLogState: LoadState<out List<ChangeUi>>,
  val eventSink: (ChangelogUiEvent) -> Unit,
) : CircuitUiState

@Immutable
sealed interface ChangeUi {
  @Immutable
  data class Version(
    val version: String,
    val date: String?,
    val collapsed: Boolean,
  ) : ChangeUi

  @Immutable
  data class Category(
    val version: String,
    val name: String,
    val itemCount: Int,
    val expandable: Boolean = false,
    val expanded: Boolean = true,
  ) : ChangeUi

  @Immutable
  data class CategoryExpandToggle(
    val version: String,
    val categoryName: String,
    val hiddenCount: Int,
    val expanded: Boolean,
  ) : ChangeUi

  @Immutable
  data class Change(
    val text: String,
    val position: Position = Position.Middle,
  ) : ChangeUi {
    enum class Position {
      Top, Middle, Bottom, Only
    }
  }
}

sealed interface ChangelogUiEvent : CircuitUiEvent {
  data object Back : ChangelogUiEvent
  data class ToggleVersion(val version: ChangeUi.Version) : ChangelogUiEvent
  data class ToggleCategory(val version: String, val categoryName: String) : ChangelogUiEvent
}
