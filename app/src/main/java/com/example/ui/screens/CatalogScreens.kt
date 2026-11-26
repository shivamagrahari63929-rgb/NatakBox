package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentStatus
import com.example.data.model.Movie
import com.example.data.model.Series
import com.example.data.model.UiState
import com.example.data.preferences.OttStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.LoadingScreenBox
import com.example.ui.components.OttPosterCard
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold

@Composable
fun MoviesCatalogScreen(
    strings: OttStrings,
    moviesState: UiState<List<Movie>>,
    searchQuery: String,
    selectedLanguage: String,
    selectedGenre: String,
    selectedAccess: String,
    onSearchChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onGenreChange: (String) -> Unit,
    onAccessChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onOpenMovie: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allMovies = (moviesState as? UiState.Success)?.data.orEmpty()
        .filter { it.status == ContentStatus.PUBLISHED.name }

    val languages = remember(allMovies) {
        listOf("ALL") + allMovies.map { it.language }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val genres = remember(allMovies) {
        listOf("ALL") + allMovies.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(allMovies, searchQuery, selectedLanguage, selectedGenre, selectedAccess) {
        allMovies.filter { m ->
            val matchesQuery = searchQuery.isBlank() ||
                m.title.contains(searchQuery, ignoreCase = true) ||
                m.description.contains(searchQuery, ignoreCase = true) ||
                (m.director?.contains(searchQuery, ignoreCase = true) == true) ||
                m.genre.contains(searchQuery, ignoreCase = true)
            val matchesLang = selectedLanguage == "ALL" || m.language.equals(selectedLanguage, ignoreCase = true)
            val matchesGenre = selectedGenre == "ALL" || m.genre.equals(selectedGenre, ignoreCase = true)
            val matchesAccess = when (selectedAccess) {
                "FREE" -> !m.premiumOnly
                "PREMIUM" -> m.premiumOnly
                else -> true
            }
            matchesQuery && matchesLang && matchesGenre && matchesAccess
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        CatalogFilterHeader(
            title = strings.navMovies,
            strings = strings,
            searchQuery = searchQuery,
            languages = languages,
            selectedLanguage = selectedLanguage,
            genres = genres,
            selectedGenre = selectedGenre,
            selectedAccess = selectedAccess,
            onSearchChange = onSearchChange,
            onLanguageChange = onLanguageChange,
            onGenreChange = onGenreChange,
            onAccessChange = onAccessChange
        )

        when (moviesState) {
            is UiState.Loading -> LoadingScreenBox()
            is UiState.Error -> ErrorRetryCard(
                message = moviesState.message,
                retryLabel = strings.retry,
                onRetry = onClearFilters,
                modifier = Modifier.padding(16.dp)
            )
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noResultsTitle,
                        subtitle = strings.noResultsSubtitle,
                        actionLabel = "Reset Filters",
                        onAction = onClearFilters,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 136.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { movie ->
                            OttPosterCard(
                                title = movie.title,
                                subtitle = "${movie.releaseYear} • ${movie.language}",
                                imageUrl = movie.posterUrl,
                                genre = movie.genre,
                                rating = movie.rating,
                                isPremium = movie.premiumOnly,
                                onClick = { onOpenMovie(movie.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesCatalogScreen(
    strings: OttStrings,
    seriesState: UiState<List<Series>>,
    searchQuery: String,
    selectedLanguage: String,
    selectedGenre: String,
    selectedAccess: String,
    onSearchChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onGenreChange: (String) -> Unit,
    onAccessChange: (String) -> Unit,
    onClearFilters: () -> Unit,
    onOpenSeries: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allSeries = (seriesState as? UiState.Success)?.data.orEmpty()
        .filter { it.status == ContentStatus.PUBLISHED.name }

    val languages = remember(allSeries) {
        listOf("ALL") + allSeries.map { it.language }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val genres = remember(allSeries) {
        listOf("ALL") + allSeries.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(allSeries, searchQuery, selectedLanguage, selectedGenre, selectedAccess) {
        allSeries.filter { s ->
            val matchesQuery = searchQuery.isBlank() ||
                s.title.contains(searchQuery, ignoreCase = true) ||
                s.description.contains(searchQuery, ignoreCase = true) ||
                s.genre.contains(searchQuery, ignoreCase = true)
            val matchesLang = selectedLanguage == "ALL" || s.language.equals(selectedLanguage, ignoreCase = true)
            val matchesGenre = selectedGenre == "ALL" || s.genre.equals(selectedGenre, ignoreCase = true)
            val matchesAccess = when (selectedAccess) {
                "FREE" -> !s.premiumOnly
                "PREMIUM" -> s.premiumOnly
                else -> true
            }
            matchesQuery && matchesLang && matchesGenre && matchesAccess
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        CatalogFilterHeader(
            title = strings.navSeries,
            strings = strings,
            searchQuery = searchQuery,
            languages = languages,
            selectedLanguage = selectedLanguage,
            genres = genres,
            selectedGenre = selectedGenre,
            selectedAccess = selectedAccess,
            onSearchChange = onSearchChange,
            onLanguageChange = onLanguageChange,
            onGenreChange = onGenreChange,
            onAccessChange = onAccessChange
        )

        when (seriesState) {
            is UiState.Loading -> LoadingScreenBox()
            is UiState.Error -> ErrorRetryCard(
                message = seriesState.message,
                retryLabel = strings.retry,
                onRetry = onClearFilters,
                modifier = Modifier.padding(16.dp)
            )
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        title = strings.noResultsTitle,
                        subtitle = strings.noResultsSubtitle,
                        actionLabel = "Reset Filters",
                        onAction = onClearFilters,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 136.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            OttPosterCard(
                                title = item.title,
                                subtitle = "${item.totalSeasons} ${strings.seasons} • ${item.language}",
                                imageUrl = item.posterUrl,
                                genre = item.genre,
                                rating = item.rating,
                                isPremium = item.premiumOnly,
                                onClick = { onOpenSeries(item.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogFilterHeader(
    title: String,
    strings: OttStrings,
    searchQuery: String,
    languages: List<String>,
    selectedLanguage: String,
    genres: List<String>,
    selectedGenre: String,
    selectedAccess: String,
    onSearchChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onGenreChange: (String) -> Unit,
    onAccessChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ElevatedSlate,
                unfocusedContainerColor = ElevatedSlate,
                focusedBorderColor = CinemaCrimson,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("catalog_search_input")
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("ALL" to strings.allAccess, "FREE" to strings.freeOnly, "PREMIUM" to strings.premiumOnly)) { (key, label) ->
                FilterChip(
                    selected = selectedAccess == key,
                    onClick = { onAccessChange(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = ObsidianBlack
                    )
                )
            }
            items(languages.filter { it != "ALL" }) { lang ->
                FilterChip(
                    selected = selectedLanguage.equals(lang, ignoreCase = true),
                    onClick = { onLanguageChange(if (selectedLanguage.equals(lang, true)) "ALL" else lang) },
                    label = { Text(lang) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaCrimson,
                        selectedLabelColor = Color.White
                    )
                )
            }
            items(genres.filter { it != "ALL" }) { genre ->
                FilterChip(
                    selected = selectedGenre.equals(genre, ignoreCase = true),
                    onClick = { onGenreChange(if (selectedGenre.equals(genre, true)) "ALL" else genre) },
                    label = { Text(genre) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaCrimson,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}
