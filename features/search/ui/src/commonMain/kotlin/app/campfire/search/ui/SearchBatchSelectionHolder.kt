// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.campfire.core.di.UserScope
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Holds staged search batch-selection state across queries and search bar open/close transitions
 * within the current [UserScope], so users can select books across multiple searches and batch
 * download or add them to playlists.
 */
@Stable
@SingleIn(UserScope::class)
@Inject
class SearchBatchSelectionHolder {

  var isSelectionMode: Boolean by mutableStateOf(false)
    private set

  val selectedItems = mutableStateMapOf<LibraryItemId, LibraryItem>()

  fun enterEmptySelectionMode() {
    isSelectionMode = true
  }

  fun startSelectionWith(item: LibraryItem) {
    isSelectionMode = true
    selectedItems[item.id] = item
  }

  fun toggleItem(item: LibraryItem) {
    if (item.id in selectedItems) {
      selectedItems.remove(item.id)
    } else {
      selectedItems[item.id] = item
    }
  }

  fun toggleSelectAll(books: List<LibraryItem>) {
    if (books.isEmpty()) return
    val allSelected = books.all { it.id in selectedItems }
    if (allSelected) {
      books.forEach { selectedItems.remove(it.id) }
    } else {
      books.forEach { selectedItems[it.id] = it }
    }
  }

  fun onHeaderSelectClick(books: List<LibraryItem>) {
    if (!isSelectionMode) {
      enterEmptySelectionMode()
    } else {
      toggleSelectAll(books)
    }
  }

  fun clearAndExit() {
    selectedItems.clear()
    isSelectionMode = false
  }
}
