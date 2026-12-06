// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.whatsnew.ui.changelog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import app.campfire.core.app.ApplicationInfo
import app.campfire.core.coroutines.LoadState
import app.campfire.core.coroutines.map
import app.campfire.core.di.UserScope
import app.campfire.whatsnew.api.Changelog
import app.campfire.whatsnew.api.WhatsNewRepository
import app.campfire.whatsnew.api.screen.ChangelogScreen
import app.campfire.whatsnew.ui.changelog.ChangeUi.Change.Position.Bottom
import app.campfire.whatsnew.ui.changelog.ChangeUi.Change.Position.Middle
import app.campfire.whatsnew.ui.changelog.ChangeUi.Change.Position.Only
import app.campfire.whatsnew.ui.changelog.ChangeUi.Change.Position.Top
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.flow

@CircuitInject(ChangelogScreen::class, UserScope::class)
@Inject
class ChangelogPresenter(
  private val navigator: Navigator,
  private val applicationInfo: ApplicationInfo,
  private val repository: WhatsNewRepository,
) : Presenter<ChangelogUiState> {

  @Composable
  override fun present(): ChangelogUiState {
    LaunchedEffect(Unit) {
      repository.dismissWhatsNew()
    }

    val collapsedVersions = rememberRetained {
      mutableStateMapOf(
        applicationInfo.versionName to false,
      )
    }
    val expandedCategories = rememberRetained {
      mutableStateMapOf<String, Boolean>()
    }

    val changeLog: LoadState<out Changelog> by remember {
      flow {
        try {
          val changelog = repository.getChangelog()
          changelog.changes
            .firstOrNull()
            ?.let {
              collapsedVersions[it.version] = false
            }
          emit(LoadState.Loaded(changelog))
        } catch (e: Exception) {
          emit(LoadState.Error)
        }
      }
    }.collectAsState(LoadState.Loading)

    val changeLogState by remember {
      derivedStateOf {
        changeLog.map { log ->
          buildUiChangelog(
            changelog = log,
            collapsedVersions = collapsedVersions,
            expandedCategories = expandedCategories,
          )
        }
      }
    }

    return ChangelogUiState(
      currentVersion = applicationInfo.versionName,
      changeLogState = changeLogState,
    ) { event ->
      when (event) {
        ChangelogUiEvent.Back -> navigator.pop()
        is ChangelogUiEvent.ToggleVersion -> {
          collapsedVersions[event.version.version] = !(collapsedVersions[event.version.version] ?: true)
        }
        is ChangelogUiEvent.ToggleCategory -> {
          val key = categoryExpansionKey(event.version, event.categoryName)
          expandedCategories[key] = !(expandedCategories[key] ?: false)
        }
      }
    }
  }
}

private const val PREVIEW_ITEMS_PER_CATEGORY = 4

private fun categoryExpansionKey(version: String, categoryName: String): String = "$version::$categoryName"

fun buildUiChangelog(
  changelog: Changelog,
  collapsedVersions: Map<String, Boolean>,
  expandedCategories: Map<String, Boolean> = emptyMap(),
): List<ChangeUi> {
  return buildList {
    changelog.changes.forEach { changes ->
      val isCollapsed = collapsedVersions[changes.version] ?: true
      add(ChangeUi.Version(changes.version, changes.date, isCollapsed))

      if (!isCollapsed) {
        changes.changes.forEach { changeSet ->
          val categoryName = changeSet.name
          val totalCount = changeSet.changes.size
          val isExpandable = categoryName != null && totalCount > PREVIEW_ITEMS_PER_CATEGORY
          val isExpanded = if (categoryName != null && isExpandable) {
            expandedCategories[categoryExpansionKey(changes.version, categoryName)] ?: false
          } else {
            true
          }

          categoryName?.let {
            add(
              ChangeUi.Category(
                version = changes.version,
                name = it,
                itemCount = totalCount,
                expandable = isExpandable,
                expanded = isExpanded,
              ),
            )
          }

          val visibleChanges = if (isExpanded) {
            changeSet.changes
          } else {
            changeSet.changes.take(PREVIEW_ITEMS_PER_CATEGORY)
          }

          visibleChanges.forEachIndexed { index, change ->
            add(
              ChangeUi.Change(
                text = change,
                position = when {
                  !isExpandable && visibleChanges.size == 1 -> Only
                  index == 0 -> Top
                  !isExpandable && index == visibleChanges.lastIndex -> Bottom
                  else -> Middle
                },
              ),
            )
          }

          if (categoryName != null && isExpandable) {
            add(
              ChangeUi.CategoryExpandToggle(
                version = changes.version,
                categoryName = categoryName,
                hiddenCount = totalCount - PREVIEW_ITEMS_PER_CATEGORY,
                expanded = isExpanded,
              ),
            )
          }
        }
      }
    }
  }
}
