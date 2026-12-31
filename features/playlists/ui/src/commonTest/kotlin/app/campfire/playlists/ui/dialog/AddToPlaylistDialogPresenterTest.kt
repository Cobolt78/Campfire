// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.playlists.ui.dialog

import app.campfire.core.coroutines.LoadState
import app.campfire.core.model.CollectionId
import app.campfire.core.model.Playlist
import app.campfire.core.model.PlaylistId
import app.campfire.home.ui.libraryItem
import app.campfire.playlists.api.PlaylistsRepository
import app.campfire.playlists.api.dialog.PlaylistDialogResult
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime

class AddToPlaylistDialogPresenterTest {

  private class RecordingPlaylistsRepository : PlaylistsRepository {
    val playlistsFlow = MutableStateFlow<List<Playlist>>(emptyList())
    val addedItems = mutableListOf<Pair<PlaylistId, Playlist.Item.Minified>>()
    val batchAddedItems = mutableListOf<Pair<PlaylistId, List<Playlist.Item.Minified>>>()

    override fun observeAllPlaylists(): Flow<List<Playlist>> = playlistsFlow
    override suspend fun refreshPlaylists() = Unit
    override fun observePlaylist(playlistId: PlaylistId, isCreatedId: Boolean): Flow<Playlist> = emptyFlow()
    override fun observePlaylistItems(playlistId: PlaylistId): Flow<List<Playlist.Item.Expanded>> = emptyFlow()
    override suspend fun createPlaylist(
      name: String,
      description: String?,
      items: List<Playlist.Item.Minified>,
    ): Result<PlaylistId> = Result.success("new-playlist")

    override suspend fun updatePlaylist(
      playlistId: PlaylistId,
      name: String,
      description: String?,
      items: List<Playlist.Item.Minified>,
    ): Result<Unit> = Result.success(Unit)

    override suspend fun deletePlaylist(playlistId: PlaylistId): Result<Unit> = Result.success(Unit)

    override suspend fun addToPlaylist(
      playlistId: PlaylistId,
      item: Playlist.Item.Minified,
    ): Result<Unit> {
      addedItems += playlistId to item
      return Result.success(Unit)
    }

    override suspend fun batchAddToPlaylist(
      playlistId: PlaylistId,
      items: List<Playlist.Item.Minified>,
    ): Result<Unit> {
      batchAddedItems += playlistId to items
      return Result.success(Unit)
    }

    override suspend fun removeFromPlaylist(
      playlistId: PlaylistId,
      item: Playlist.Item.Minified,
    ): Result<Unit> = Result.success(Unit)

    override suspend fun createPlaylistFromCollection(collectionId: CollectionId): Result<PlaylistId> =
      Result.success("from-collection")
  }

  private val now = LocalDateTime(2026, 12, 31, 12, 0)

  private fun playlist(id: String, vararg items: Pair<String, String?>): Playlist = Playlist(
    id = id,
    name = "Playlist $id",
    description = null,
    lastUpdatedAt = now,
    createdAt = now,
    items = items.mapIndexed { index, (itemId, episodeId) ->
      Playlist.Item.Expanded(
        index = index,
        libraryItemId = itemId,
        episodeId = episodeId,
        libraryItem = libraryItem(id = itemId),
      )
    },
  )

  private fun minified(itemId: String, episodeId: String? = null) = Playlist.Item.Minified(
    index = -1,
    libraryItemId = itemId,
    episodeId = episodeId,
  )

  @Test
  fun `playlists containing the book are pinned to the top in original relative order`() = runTest {
    val repository = RecordingPlaylistsRepository()
    repository.playlistsFlow.value = listOf(
      playlist("A", "other-1" to null),
      playlist("B", "book-1" to null),
      playlist("C", "other-2" to null),
      playlist("D", "other-3" to null, "book-1" to null),
    )

    val presenter = AddToPlaylistDialogPresenter(
      items = listOf(minified("book-1")),
      onDismiss = {},
      playlistsRepository = repository,
    )

    presenter.test {
      var state = awaitItem()
      while (state.playlists !is LoadState.Loaded) {
        state = awaitItem()
      }
      val ids = state.playlists.data.map { it.id }
      assertThat(ids).containsExactly("B", "D", "A", "C")
      assertThat(state.playlistIdsContainingAll).isEqualTo(setOf("B", "D"))
      assertThat(state.targetItemCount).isEqualTo(1)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `podcast episode membership matches exact episodeId and does not match sibling episodes`() = runTest {
    val repository = RecordingPlaylistsRepository()
    repository.playlistsFlow.value = listOf(
      playlist("ep1-only", "podcast-1" to "ep-1"),
      playlist("ep2-only", "podcast-1" to "ep-2"),
    )

    val presenter = AddToPlaylistDialogPresenter(
      items = listOf(minified("podcast-1", episodeId = "ep-1")),
      onDismiss = {},
      playlistsRepository = repository,
    )

    presenter.test {
      var state = awaitItem()
      while (state.playlists !is LoadState.Loaded) {
        state = awaitItem()
      }
      assertThat(state.playlists.data.map { it.id })
        .containsExactly("ep1-only", "ep2-only")
      assertThat(state.playlistIdsContainingAll).isEqualTo(setOf("ep1-only"))
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `batch add sorts full matches then partial matches then remaining playlists`() = runTest {
    val repository = RecordingPlaylistsRepository()
    repository.playlistsFlow.value = listOf(
      playlist("none", "other" to null),
      playlist("partial", "book-1" to null),
      playlist("full", "book-1" to null, "book-2" to null),
      playlist("partial-2", "book-2" to null),
    )

    val presenter = AddToPlaylistDialogPresenter(
      items = listOf(minified("book-1"), minified("book-2")),
      onDismiss = {},
      playlistsRepository = repository,
    )

    presenter.test {
      var state = awaitItem()
      while (state.playlists !is LoadState.Loaded) {
        state = awaitItem()
      }
      assertThat(state.playlists.data.map { it.id })
        .containsExactly("full", "partial", "partial-2", "none")
      assertThat(state.playlistIdsContainingAll).isEqualTo(setOf("full"))
      assertThat(state.playlistMatchCounts).isEqualTo(
        mapOf(
          "none" to 0,
          "partial" to 1,
          "full" to 2,
          "partial-2" to 1,
        ),
      )
      assertThat(state.targetItemCount).isEqualTo(2)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `clicking a playlist that already contains the book does not call addToPlaylist`() = runTest {
    val repository = RecordingPlaylistsRepository()
    val existing = playlist("existing", "book-1" to null)
    repository.playlistsFlow.value = listOf(existing)
    val dismissed = mutableListOf<PlaylistDialogResult>()

    val presenter = AddToPlaylistDialogPresenter(
      items = listOf(minified("book-1")),
      onDismiss = { dismissed += it },
      playlistsRepository = repository,
    )

    presenter.test {
      var state = awaitItem()
      while (state.playlists !is LoadState.Loaded) {
        state = awaitItem()
      }
      state.eventSink(AddToPlaylistViewEvent.PlaylistClicked(existing))
      expectNoEvents()
      assertThat(repository.addedItems).isEmpty()
      assertThat(dismissed).isEmpty()
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `clicking a playlist without the book calls addToPlaylist and dismisses with Existing`() = runTest {
    val repository = RecordingPlaylistsRepository()
    val target = playlist("target", "other" to null)
    repository.playlistsFlow.value = listOf(target)
    val dismissed = mutableListOf<PlaylistDialogResult>()
    val item = minified("book-1")

    val presenter = AddToPlaylistDialogPresenter(
      items = listOf(item),
      onDismiss = { dismissed += it },
      playlistsRepository = repository,
    )

    presenter.test {
      var state = awaitItem()
      while (state.playlists !is LoadState.Loaded) {
        state = awaitItem()
      }
      state.eventSink(AddToPlaylistViewEvent.PlaylistClicked(target))
      var updated = awaitItem()
      while (updated.addLoadingState !is AddLoadingState.Playlist) {
        updated = awaitItem()
      }
      assertThat(repository.addedItems).containsExactly("target" to item)
      assertThat(dismissed).containsExactly(PlaylistDialogResult.Existing("target"))
      cancelAndIgnoreRemainingEvents()
    }
  }
}
