// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.ui.composables

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.Close
import app.campfire.common.compose.icons.rounded.History
import app.campfire.common.compose.icons.rounded.SelectAll
import app.campfire.common.compose.layout.ContentLayout
import app.campfire.common.compose.layout.LocalContentLayout
import app.campfire.common.compose.widgets.AuthorCard
import app.campfire.common.compose.widgets.EmptyState
import app.campfire.common.compose.widgets.ItemCollectionCard
import app.campfire.common.compose.widgets.LibraryItemCard
import app.campfire.common.compose.widgets.LoadingState
import app.campfire.core.model.Author
import app.campfire.core.model.BasicSearchResult
import app.campfire.core.model.LibraryItem
import app.campfire.core.model.LibraryItemId
import app.campfire.core.model.Series
import app.campfire.core.model.sortedBySeriesSequence
import app.campfire.core.offline.OfflineStatus
import app.campfire.search.api.SearchResult
import campfire.features.search.ui.generated.resources.Res
import campfire.features.search.ui.generated.resources.header_authors
import campfire.features.search.ui.generated.resources.header_books
import campfire.features.search.ui.generated.resources.header_genres
import campfire.features.search.ui.generated.resources.header_narrators
import campfire.features.search.ui.generated.resources.header_series
import campfire.features.search.ui.generated.resources.header_tags
import campfire.features.search.ui.generated.resources.search_results_empty_message
import campfire.features.search.ui.generated.resources.search_results_error_message
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract
import org.jetbrains.compose.resources.stringResource

private val SearchEmptyImageSize = 200.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SearchResultContent(
  query: String,
  results: SearchResult,
  offlineStatus: (LibraryItemId) -> OfflineStatus,
  onBookClick: (LibraryItem) -> Unit,
  onAuthorClick: (Author) -> Unit,
  onSeriesClick: (Series) -> Unit,
  onTagClick: (BasicSearchResult) -> Unit,
  onGenreClick: (BasicSearchResult) -> Unit,
  onNarratorClick: (BasicSearchResult) -> Unit,
  modifier: Modifier = Modifier,
  recentSearches: List<String> = emptyList(),
  matchingRecentSearches: List<String> = emptyList(),
  isSearchingRemote: Boolean = false,
  isSelectable: Boolean = false,
  isSelected: (LibraryItemId) -> Boolean = { false },
  onSelectAllBooks: () -> Unit = {},
  onSeriesLongClick: (Series) -> Unit = {},
  onRecentSearchClick: (String) -> Unit = {},
  onDeleteRecentSearch: (String) -> Unit = {},
  onClearRecentSearches: () -> Unit = {},
) = SharedElementTransitionLayout {
  Column(modifier = modifier.fillMaxSize()) {
    if (query.isNotBlank() && isSearchingRemote) {
      LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }

    if (query.isNotBlank() && matchingRecentSearches.isNotEmpty()) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(
          items = matchingRecentSearches,
          key = { it },
        ) { suggestion ->
          SuggestionChip(
            onClick = { onRecentSearchClick(suggestion) },
            icon = {
              Icon(
                imageVector = CampfireIcons.Rounded.History,
                contentDescription = null,
              )
            },
            label = { Text(suggestion) },
          )
        }
      }
    }

    when (results) {
      SearchResult.Error -> EmptyState(
        message = stringResource(resource = Res.string.search_results_error_message),
        modifier = Modifier.weight(1f).padding(vertical = 16.dp),
        imageSize = SearchEmptyImageSize,
      )
      SearchResult.Loading -> LoadingState(Modifier.fillMaxSize())
      is SearchResult.Success -> if (results.isEmpty && query.isNotBlank()) {
        EmptyState(
          message = {
            Text(
              text = buildAnnotatedString {
                append(stringResource(Res.string.search_results_empty_message))
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                  append("\"")
                  append(query)
                  append("\"")
                }
              },
            )
          },
          modifier = Modifier.weight(1f).padding(vertical = 16.dp),
          imageSize = SearchEmptyImageSize,
        )
      } else if (results.isEmpty && query.isBlank()) {
        if (recentSearches.isNotEmpty()) {
          RecentSearchesList(
            recentSearches = recentSearches,
            onRecentSearchClick = onRecentSearchClick,
            onDeleteRecentSearch = onDeleteRecentSearch,
            onClearRecentSearches = onClearRecentSearches,
            modifier = Modifier.weight(1f),
          )
        } else {
          EmptyState(
            message = "Your next adventure is just a \nsearch away!",
            modifier = Modifier.weight(1f).padding(vertical = 16.dp),
            imageSize = SearchEmptyImageSize,
          )
        }
      } else {
        CompositionLocalProvider(
          LocalContentLayout provides ContentLayout.Root,
        ) {
          SuccessContent(
            result = results,
            offlineStatus = offlineStatus,
            isSelectable = isSelectable,
            isSelected = isSelected,
            onSelectAllBooks = onSelectAllBooks,
            onBookClick = onBookClick,
            onNarratorClick = onNarratorClick,
            onAuthorClick = onAuthorClick,
            onSeriesClick = onSeriesClick,
            onSeriesLongClick = onSeriesLongClick,
            onTagClick = onTagClick,
            onGenreClick = onGenreClick,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun RecentSearchesList(
  recentSearches: List<String>,
  onRecentSearchClick: (String) -> Unit,
  onDeleteRecentSearch: (String) -> Unit,
  onClearRecentSearches: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(vertical = 8.dp),
  ) {
    item(key = "recent_header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Recent searches",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClearRecentSearches) {
          Text("Clear all")
        }
      }
    }

    items(
      items = recentSearches,
      key = { it },
    ) { query ->
      ListItem(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onRecentSearchClick(query) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
          Icon(
            imageVector = CampfireIcons.Rounded.History,
            contentDescription = null,
          )
        },
        headlineContent = {
          Text(
            text = query,
            maxLines = 1,
          )
        },
        trailingContent = {
          IconButton(onClick = { onDeleteRecentSearch(query) }) {
            Icon(
              imageVector = CampfireIcons.Rounded.Close,
              contentDescription = "Remove recent search",
            )
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuccessContent(
  result: SearchResult.Success,
  offlineStatus: (LibraryItemId) -> OfflineStatus,
  isSelectable: Boolean,
  isSelected: (LibraryItemId) -> Boolean,
  onSelectAllBooks: () -> Unit,
  onBookClick: (LibraryItem) -> Unit,
  onAuthorClick: (Author) -> Unit,
  onSeriesClick: (Series) -> Unit,
  onSeriesLongClick: (Series) -> Unit,
  onTagClick: (BasicSearchResult) -> Unit,
  onGenreClick: (BasicSearchResult) -> Unit,
  onNarratorClick: (BasicSearchResult) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(100.dp),
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(
      start = 16.dp,
      top = 8.dp,
      end = 16.dp,
      bottom = if (isSelectable) 88.dp else 8.dp,
    ),
  ) {
    // Books
    result.books.ifNotEmpty { books ->
      item(
        key = "books",
        span = { GridItemSpan(maxLineSpan) },
        contentType = "header",
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(Res.string.header_books),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .weight(1f)
              .padding(vertical = 16.dp),
          )
          if (!isSelectable) {
            IconButton(onClick = onSelectAllBooks) {
              Icon(
                imageVector = CampfireIcons.Rounded.SelectAll,
                contentDescription = "Select books",
              )
            }
          }
        }
      }
      items(
        items = books,
        key = { it.id },
      ) { book ->
        LibraryItemCard(
          item = book,
          offlineStatus = offlineStatus(book.id),
          isSelectable = isSelectable,
          selected = isSelected(book.id),
          onClick = { onBookClick(book) },
          modifier = Modifier.animateItem(),
          colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        )
      }
    }

    // Authors
    result.authors.ifNotEmpty { authors ->
      headerItem("authors") { stringResource(Res.string.header_authors) }
      items(
        items = authors,
        key = { it.id },
      ) { author ->
        AuthorCard(
          author = author,
          onClick = { onAuthorClick(author) },
          modifier = Modifier.animateItem(),
          colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        )
      }
    }

    // Series
    result.series.ifNotEmpty { series ->
      headerItem("series") { stringResource(Res.string.header_series) }
      items(
        items = series,
        key = { it.id },
        span = { GridItemSpan(2) },
      ) { s ->
        ItemCollectionCard(
          sharedTransitionKey = s.id,
          name = s.name,
          description = s.description,
          items = s.books
            ?.sortedBySeriesSequence(s.id)
            ?: emptyList(),
          itemSize = 100.dp,
          onClick = { onSeriesClick(s) },
          onLongClick = { onSeriesLongClick(s) },
          colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(),
        )
      }
    }

    // Narrators
    result.narrators.ifNotEmpty { narrators ->
      headerItem("narrators") { stringResource(Res.string.header_narrators) }
      item(
        span = { GridItemSpan(maxLineSpan) },
      ) {
        FlowRow(
          modifier = modifier,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          narrators.forEach { narrator ->
            BasicSearchResultChip(
              result = narrator,
              modifier = Modifier.clickable {
                onNarratorClick(narrator)
              },
            )
          }
        }
      }
    }

    // Tags
    result.tags.ifNotEmpty { tags ->
      headerItem("tags") { stringResource(Res.string.header_tags) }
      item(
        span = { GridItemSpan(maxLineSpan) },
      ) {
        FlowRow(
          modifier = modifier.animateItem(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          tags.forEach { tag ->
            BasicSearchResultChip(
              result = tag,
              modifier = Modifier.clickable {
                onTagClick(tag)
              },
            )
          }
        }
      }
    }

    // Narrators
    result.genres.ifNotEmpty { genres ->
      headerItem("genres") { stringResource(Res.string.header_genres) }
      item(
        span = { GridItemSpan(maxLineSpan) },
      ) {
        FlowRow(
          modifier = modifier,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          genres.forEach { genre ->
            BasicSearchResultChip(
              result = genre,
              modifier = Modifier.clickable {
                onGenreClick(genre)
              },
            )
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

fun LazyGridScope.headerItem(key: Any?, title: @Composable () -> String) {
  item(
    key = key,
    span = { GridItemSpan(maxLineSpan) },
    contentType = "header",
  ) {
    Text(
      text = title(),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier
        .padding(
          vertical = 16.dp,
        )
        .animateItem(),
    )
  }
}

@OptIn(ExperimentalContracts::class)
private inline fun <T> List<T>.ifNotEmpty(block: (List<T>) -> Unit) {
  contract {
    callsInPlace(block, InvocationKind.AT_MOST_ONCE)
  }
  if (isNotEmpty()) block(this)
}
