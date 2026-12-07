// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.search.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface SearchRepository {

  fun searchCurrentLibrary(query: String): Flow<SearchResult>

  fun getCachedResult(query: String): SearchResult.Success? = null

  fun observeRecentSearches(limit: Int = 20): Flow<List<String>> = emptyFlow()

  suspend fun recordRecentSearch(query: String) {}

  suspend fun removeRecentSearch(query: String) {}

  suspend fun clearRecentSearches() {}

  suspend fun searchLocalCache(query: String, limit: Int = 20): SearchResult.Success = SearchResult.Empty
}
