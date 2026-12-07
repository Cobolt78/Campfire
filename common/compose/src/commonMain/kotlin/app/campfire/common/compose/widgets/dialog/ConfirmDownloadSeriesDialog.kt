// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.common.compose.widgets.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.campfire.core.extensions.asReadableBytes
import app.campfire.core.model.LibraryItem

@Composable
fun ConfirmDownloadSeriesDialog(
  unlistenedItems: List<LibraryItem>,
  completedItems: List<LibraryItem>,
  onConfirm: (List<LibraryItem>) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (unlistenedItems.isEmpty() && completedItems.isEmpty()) {
    AlertDialog(
      modifier = modifier,
      onDismissRequest = onDismissRequest,
      title = { Text("Already downloaded") },
      text = { Text("All books in this series are already downloaded.") },
      confirmButton = {
        TextButton(onClick = onDismissRequest) {
          Text("OK")
        }
      },
    )
    return
  }

  var includeCompleted by remember { mutableStateOf(false) }

  val targetItems = remember(includeCompleted, unlistenedItems, completedItems) {
    when {
      unlistenedItems.isEmpty() -> completedItems
      includeCompleted -> unlistenedItems + completedItems
      else -> unlistenedItems
    }
  }

  val totalBytes = remember(targetItems) {
    targetItems.sumOf { it.media.sizeInBytes }
  }

  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismissRequest,
    title = { Text("Download series") },
    text = {
      Column {
        if (unlistenedItems.isNotEmpty()) {
          val bookWord = if (targetItems.size == 1) "book" else "books"
          val prefix = if (includeCompleted) "${targetItems.size} $bookWord" else "${unlistenedItems.size} unlistened $bookWord"
          Text(
            buildAnnotatedString {
              append("Download ")
              withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(prefix)
              }
              if (totalBytes > 0L) {
                append(" (~${totalBytes.asReadableBytes()})")
              }
              append("?")
            },
          )

          if (completedItems.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clickable { includeCompleted = !includeCompleted }
                .padding(vertical = 4.dp),
            ) {
              val completedWord = if (completedItems.size == 1) "book" else "books"
              Checkbox(
                checked = includeCompleted,
                onCheckedChange = { includeCompleted = it },
              )
              Text(
                text = "Include ${completedItems.size} completed $completedWord",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        } else {
          val completedWord = if (completedItems.size == 1) "book" else "books"
          Text(
            buildAnnotatedString {
              append("Download all ")
              withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append("${completedItems.size} completed $completedWord")
              }
              if (totalBytes > 0L) {
                append(" (~${totalBytes.asReadableBytes()})")
              }
              append("?")
            },
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(targetItems) }) {
        Text("Download")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismissRequest) {
        Text("Cancel")
      }
    },
  )
}
