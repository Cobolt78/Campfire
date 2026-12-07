// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.common.compose.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.Close
import app.campfire.common.compose.icons.rounded.Delete
import app.campfire.common.compose.icons.rounded.Download
import app.campfire.common.compose.icons.rounded.PlaylistAdd
import app.campfire.common.compose.icons.rounded.SelectAll

@Composable
fun BatchSelectionTopAppBar(
  selectedCount: Int,
  canDownload: Boolean,
  hasUndownloadedSelected: Boolean,
  hasDownloadedSelected: Boolean,
  onClose: () -> Unit,
  onDownloadSelected: () -> Unit,
  onDeleteDownloadsSelected: () -> Unit,
  onAddToPlaylistSelected: () -> Unit,
  modifier: Modifier = Modifier,
  onSelectAll: (() -> Unit)? = null,
  scrollBehavior: TopAppBarScrollBehavior? = null,
) {
  CampfireTopAppBar(
    modifier = modifier,
    title = {
      Text(
        text = "$selectedCount selected",
        fontWeight = FontWeight.SemiBold,
      )
    },
    navigationIcon = {
      IconButtonTooltip(text = "Clear selection") {
        IconButton(onClick = onClose) {
          Icon(
            imageVector = CampfireIcons.Rounded.Close,
            contentDescription = "Clear selection",
          )
        }
      }
    },
    actions = {
      if (onSelectAll != null) {
        IconButtonTooltip(text = "Select all") {
          IconButton(onClick = onSelectAll) {
            Icon(
              imageVector = CampfireIcons.Rounded.SelectAll,
              contentDescription = "Select all",
            )
          }
        }
      }
      if (canDownload && hasUndownloadedSelected) {
        IconButtonTooltip(text = "Download selected") {
          IconButton(onClick = onDownloadSelected) {
            Icon(
              imageVector = CampfireIcons.Rounded.Download,
              contentDescription = "Download selected",
            )
          }
        }
      }
      if (hasDownloadedSelected) {
        IconButtonTooltip(text = "Remove downloads") {
          IconButton(onClick = onDeleteDownloadsSelected) {
            Icon(
              imageVector = CampfireIcons.Rounded.Delete,
              contentDescription = "Remove downloads",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
      if (selectedCount > 0) {
        IconButtonTooltip(text = "Add to playlist") {
          IconButton(onClick = onAddToPlaylistSelected) {
            Icon(
              imageVector = CampfireIcons.Rounded.PlaylistAdd,
              contentDescription = "Add to playlist",
            )
          }
        }
      }
    },
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    windowInsets = WindowInsets(),
    contentPadding = WindowInsets.statusBars.asPaddingValues(),
    scrollBehavior = scrollBehavior ?: TopAppBarDefaults.pinnedScrollBehavior(),
  )
}

@Composable
fun CompactBatchSelectionBar(
  selectedCount: Int,
  canDownload: Boolean,
  hasUndownloadedSelected: Boolean,
  hasDownloadedSelected: Boolean,
  onClose: () -> Unit,
  onDownloadSelected: () -> Unit,
  onDeleteDownloadsSelected: () -> Unit,
  onAddToPlaylistSelected: () -> Unit,
  modifier: Modifier = Modifier,
  onSelectAll: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding(),
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    tonalElevation = 6.dp,
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      IconButton(onClick = onClose) {
        Icon(
          imageVector = CampfireIcons.Rounded.Close,
          contentDescription = "Clear selection",
        )
      }
      Text(
        text = "$selectedCount selected",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.weight(1f))
      if (onSelectAll != null) {
        IconButton(onClick = onSelectAll) {
          Icon(
            imageVector = CampfireIcons.Rounded.SelectAll,
            contentDescription = "Select all",
          )
        }
      }
      if (canDownload && hasUndownloadedSelected) {
        IconButton(onClick = onDownloadSelected) {
          Icon(
            imageVector = CampfireIcons.Rounded.Download,
            contentDescription = "Download selected",
          )
        }
      }
      if (hasDownloadedSelected) {
        IconButton(onClick = onDeleteDownloadsSelected) {
          Icon(
            imageVector = CampfireIcons.Rounded.Delete,
            contentDescription = "Remove downloads",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
      if (selectedCount > 0) {
        IconButton(onClick = onAddToPlaylistSelected) {
          Icon(
            imageVector = CampfireIcons.Rounded.PlaylistAdd,
            contentDescription = "Add to playlist",
          )
        }
      }
    }
  }
}
