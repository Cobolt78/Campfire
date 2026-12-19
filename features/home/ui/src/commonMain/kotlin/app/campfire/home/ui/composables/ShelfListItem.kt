// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.home.ui.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.campfire.core.model.Author
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.MediaProgress
import app.campfire.core.model.PodcastEpisodeId
import app.campfire.core.model.Series
import app.campfire.core.model.ShelfEntity
import app.campfire.core.offline.OfflineStatus
import app.campfire.home.api.model.ShelfIds
import app.campfire.home.ui.UiShelf

@Composable
fun ShelfListItem(
  shelf: UiShelf<ShelfEntity>,
  offlineStatus: (LibraryItemId, PodcastEpisodeId?) -> OfflineStatus,
  progressStatus: (LibraryItemId, PodcastEpisodeId?) -> MediaProgress?,
  onItemClick: (Any) -> Unit,
  onViewAllUpcomingClick: () -> Unit,
  onHeaderClick: ((String) -> Unit)? = null,
  onHeaderLongClick: (() -> Unit)? = null,
  onRefreshDiscoveriesClick: (() -> Unit)? = null,
  isRefreshingDiscoveries: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val isDiscover = shelf.id.startsWith(ShelfIds.Discover)
  val isSupportedClickableShelf = when {
    shelf.id.startsWith(ShelfIds.ContinueListening) -> true
    shelf.id.startsWith(ShelfIds.ListenAgain) -> true
    shelf.id.startsWith(ShelfIds.RecentlyAdded) -> true
    shelf.id.startsWith(ShelfIds.RecentSeries) -> true
    shelf.id.startsWith(ShelfIds.ContinueSeries) -> true
    shelf.id == "downloads" -> true
    shelf.id.startsWith(ShelfIds.UpcomingReleases) -> true
    shelf.id.startsWith(ShelfIds.NewestAuthors) -> true
    else -> false
  }

  val listState = rememberLazyListState()

  val shouldResetOnUpdate = isDiscover ||
    shelf.id == "downloads" ||
    shelf.id.startsWith(ShelfIds.RecentlyAdded) ||
    shelf.id.startsWith(ShelfIds.RecentSeries) ||
    shelf.id.startsWith(ShelfIds.ContinueListening) ||
    shelf.id.startsWith(ShelfIds.ListenAgain)

  if (shouldResetOnUpdate) {
    val entityIdsKey = shelf.entities.dataOrNull?.joinToString("\u0000") { entity ->
      when (entity) {
        is LibraryItem -> entity.id
        is Author -> entity.id
        is Series -> entity.id
        is ShelfEntity.EpisodeShelfEntry -> "${entity.libraryItem.id}_${entity.recentEpisode.id}"
        is ShelfEntity.UpcomingBookShelfEntry -> entity.id
      }
    }
    var lastEntityIdsKey by rememberSaveable(shelf.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(entityIdsKey) {
      if (entityIdsKey == null) return@LaunchedEffect
      val previous = lastEntityIdsKey
      lastEntityIdsKey = entityIdsKey
      if (previous != null && previous != entityIdsKey) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
          listState.scrollToItem(0)
        }
      }
    }
  }

  Column(
    modifier = modifier,
  ) {
    ShelfHeader(
      shelf = shelf,
      onHeaderClick = if (isSupportedClickableShelf && onHeaderClick != null) {
        { onHeaderClick(shelf.id) }
      } else {
        null
      },
      onHeaderLongClick = onHeaderLongClick,
      onRefreshClick = if (isDiscover && onRefreshDiscoveriesClick != null) onRefreshDiscoveriesClick else null,
      isRefreshing = isDiscover && isRefreshingDiscoveries,
    )
    ShelfContent(
      shelf = shelf,
      offlineStatus = offlineStatus,
      progressStatus = progressStatus,
      onItemClick = onItemClick,
      onViewAllUpcomingClick = onViewAllUpcomingClick,
      state = listState,
    )
  }
}
