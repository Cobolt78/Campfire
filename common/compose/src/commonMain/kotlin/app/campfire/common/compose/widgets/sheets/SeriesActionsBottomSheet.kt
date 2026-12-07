// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.common.compose.widgets.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.campfire.common.compose.icons.CampfireIcons
import app.campfire.common.compose.icons.rounded.Download
import app.campfire.common.compose.icons.rounded.PlaylistAdd
import app.campfire.core.model.LibraryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesActionsBottomSheet(
  seriesName: String,
  books: List<LibraryItem>?,
  canDownload: Boolean,
  onDownloadSeries: (List<LibraryItem>) -> Unit,
  onAddSeriesToPlaylist: (List<LibraryItem>) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 16.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = seriesName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          val subtitle = when {
            books == null -> "Loading books…"
            books.size == 1 -> "1 book"
            else -> "${books.size} books"
          }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (books == null) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
          )
        }
      }

      HorizontalDivider(Modifier.padding(vertical = 8.dp))

      val resolvedBooks = books.orEmpty()
      val actionsEnabled = resolvedBooks.isNotEmpty()

      if (canDownload) {
        ListItem(
          headlineContent = { Text("Download entire series") },
          leadingContent = {
            Icon(
              imageVector = CampfireIcons.Rounded.Download,
              contentDescription = null,
            )
          },
          colors = ListItemDefaults.colors(containerColor = Color.Transparent),
          modifier = Modifier.clickable(enabled = actionsEnabled) {
            onDownloadSeries(resolvedBooks)
          },
        )
      }

      ListItem(
        headlineContent = { Text("Add entire series to playlist") },
        leadingContent = {
          Icon(
            imageVector = CampfireIcons.Rounded.PlaylistAdd,
            contentDescription = null,
          )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled = actionsEnabled) {
          onAddSeriesToPlaylist(resolvedBooks)
        },
      )

      Spacer(Modifier.size(8.dp))
    }
  }
}
