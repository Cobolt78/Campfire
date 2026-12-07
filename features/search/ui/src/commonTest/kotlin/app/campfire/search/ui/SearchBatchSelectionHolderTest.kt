// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui

import app.campfire.home.ui.libraryItem
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test

class SearchBatchSelectionHolderTest {

  @Test
  fun headerSelect_entersEmptyOnFirstTap_andSelectsAllOnSecondTap() {
    val holder = SearchBatchSelectionHolder()
    val book1 = libraryItem(id = "book-1")
    val book2 = libraryItem(id = "book-2")
    val currentBooks = listOf(book1, book2)

    // First tap enters selection mode with 0 selected
    holder.onHeaderSelectClick(currentBooks)
    assertThat(holder.isSelectionMode).isTrue()
    assertThat(holder.selectedItems).isEmpty()

    // Second tap selects all books in current results
    holder.onHeaderSelectClick(currentBooks)
    assertThat(holder.isSelectionMode).isTrue()
    assertThat(holder.selectedItems.keys.toList()).containsExactly("book-1", "book-2")

    // Third tap clears current books while staying in selection mode
    holder.onHeaderSelectClick(currentBooks)
    assertThat(holder.isSelectionMode).isTrue()
    assertThat(holder.selectedItems).isEmpty()
  }

  @Test
  fun selectionPersistsAcrossQueries_andClearExits() {
    val holder = SearchBatchSelectionHolder()
    val sandersonBook = libraryItem(id = "mistborn-1")
    val herbertBook = libraryItem(id = "dune-1")

    holder.enterEmptySelectionMode()
    holder.toggleItem(sandersonBook)
    assertThat(holder.selectedItems.keys.toList()).containsExactly("mistborn-1")

    // User searches a second query and marks a second book
    holder.toggleItem(herbertBook)
    assertThat(holder.selectedItems.keys.toList()).containsExactly("mistborn-1", "dune-1")

    // Toggling select-all on current query only affects current query's results
    val herbertBook2 = libraryItem(id = "dune-2")
    holder.toggleSelectAll(listOf(herbertBook, herbertBook2))
    assertThat(holder.selectedItems.keys.toList()).containsExactly("mistborn-1", "dune-1", "dune-2")

    holder.toggleSelectAll(listOf(herbertBook, herbertBook2))
    assertThat(holder.selectedItems.keys.toList()).containsExactly("mistborn-1")

    holder.clearAndExit()
    assertThat(holder.isSelectionMode).isFalse()
    assertThat(holder.selectedItems).isEmpty()
  }
}
