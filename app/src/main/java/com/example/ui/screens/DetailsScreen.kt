package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdvertisementConfig
import com.example.data.model.AppSettings
import com.example.data.model.ContentType
import com.example.data.model.Episode
import com.example.data.model.Movie
import com.example.data.model.Series
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.preferences.OttStrings
import com.example.ui.components.AdSlotBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingScreenBox
import com.example.ui.components.PosterArtwork
import com.example.ui.components.PremiumBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal

@Composable
fun MovieDetailsScreen(
    movie: Movie?,
    strings: OttStrings,
    userProfile: UserProfile?,
    appSettings: AppSettings,
    nativeAd: AdvertisementConfig?,
    isSaved: Boolean,
    historyEntry: WatchHistoryEntry?,
    onBack: () -> Unit,
    onPlayMovie: (Movie, Long) -> Unit,
    onPlayTrailer: (Movie) -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (movie == null) {
        LoadingScreenBox(modifier = modifier.background(ObsidianBlack))
        return
    }

    var showPremiumGate by remember { mutableStateOf(false) }
    val userCanWatch = !movie.premiumOnly || (userProfile?.isPremiumActive == true)
    val resumeSeconds = historyEntry?.progressSeconds ?: 0L

    if (showPremiumGate) {
        PremiumRequiredDialog(
            strings = strings,
            onUpgrade = {
                showPremiumGate = false
                onOpenSubscriptions()
            },
            onDismiss = { showPremiumGate = false }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                PosterArtwork(
                    imageUrl = movie.backdropUrl.ifBlank { movie.posterUrl },
                    contentDescription = movie.title,
                    fallbackGenre = movie.genre,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.35f),
                                    ObsidianBlack.copy(alpha = 0.55f),
                                    ObsidianBlack
                                )
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .align(Alignment.TopStart)
                        .testTag("details_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (movie.premiumOnly) PremiumBadge()
                        StatusPill(text = movie.ageRating, color = Color.White)
                        StatusPill(text = movie.language, color = RoyalGold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!movie.originalTitle.isNullOrBlank()) {
                        Text(
                            text = movie.originalTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(String.format("%.1f", movie.rating), style = MaterialTheme.typography.titleMedium)
                    }
                    Text("• ${movie.releaseYear}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• ${movie.durationMinutes} min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• ${movie.genre}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (userCanWatch) onPlayMovie(movie, resumeSeconds)
                        else showPremiumGate = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (userCanWatch) CinemaCrimson else RoyalGold,
                        contentColor = if (userCanWatch) Color.White else ObsidianBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("movie_play_button")
                ) {
                    Icon(
                        imageVector = if (userCanWatch) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    val label = when {
                        !userCanWatch -> strings.upgradeToPremium
                        resumeSeconds > 15L -> "${strings.resumeWatching} (${resumeSeconds / 60}m)"
                        else -> strings.watchNow
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("movie_watchlist_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isSaved) RoyalGold else MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSaved) strings.addedToList else strings.myList)
                    }
                    if (!movie.trailerUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onPlayTrailer(movie) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("movie_trailer_button")
                        ) {
                            Icon(Icons.Rounded.Theaters, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Trailer")
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = movie.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!movie.director.isNullOrBlank() || movie.cast.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!movie.director.isNullOrBlank()) {
                                Text(
                                    text = "${strings.directorLabel}: ${movie.director}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            if (movie.cast.isNotEmpty()) {
                                Text(
                                    text = "${strings.castLabel}: ${movie.cast.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (appSettings.adsEnabled && nativeAd != null && (userProfile?.isPremiumActive != true || !nativeAd.adFreeForPremium)) {
            item {
                Spacer(Modifier.height(18.dp))
                AdSlotBanner(
                    adConfig = nativeAd,
                    sponsoredLabel = strings.sponsoredAdLabel,
                    onUpgradeClick = onOpenSubscriptions,
                    upgradeLabel = strings.upgradeToPremium
                )
            }
        }
    }
}

@Composable
fun SeriesDetailsScreen(
    series: Series?,
    episodesState: UiState<List<Episode>>,
    strings: OttStrings,
    userProfile: UserProfile?,
    isSaved: Boolean,
    historyEntry: WatchHistoryEntry?,
    onBack: () -> Unit,
    onPlayEpisode: (Series, Episode, List<Episode>, Long) -> Unit,
    onToggleWatchlist: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (series == null) {
        LoadingScreenBox(modifier = modifier.background(ObsidianBlack))
        return
    }

    val episodes = (episodesState as? UiState.Success)?.data.orEmpty()
    val seasonNumbers = remember(episodes, series.totalSeasons) {
        val fromEps = episodes.map { it.seasonNumber }.distinct().sorted()
        if (fromEps.isNotEmpty()) fromEps else (1L..series.totalSeasons.coerceAtLeast(1L)).toList()
    }
    var selectedSeason by remember(seasonNumbers) { mutableLongStateOf(seasonNumbers.firstOrNull() ?: 1L) }
    var showPremiumGate by remember { mutableStateOf(false) }

    val userCanWatch = !series.premiumOnly || (userProfile?.isPremiumActive == true)
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }.sortedBy { it.episodeNumber }
    }

    if (showPremiumGate) {
        PremiumRequiredDialog(
            strings = strings,
            onUpgrade = {
                showPremiumGate = false
                onOpenSubscriptions()
            },
            onDismiss = { showPremiumGate = false }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
            ) {
                PosterArtwork(
                    imageUrl = series.backdropUrl.ifBlank { series.posterUrl },
                    contentDescription = series.title,
                    fallbackGenre = series.genre,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.3f),
                                    ObsidianBlack.copy(alpha = 0.6f),
                                    ObsidianBlack
                                )
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.65f))
                        .align(Alignment.TopStart)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (series.premiumOnly) PremiumBadge()
                        StatusPill(text = "${series.totalSeasons} ${strings.seasons}", color = RoyalGold)
                        StatusPill(text = series.language, color = Color.White)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = series.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = series.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    val firstOrResumeEp = remember(episodes, historyEntry) {
                        episodes.firstOrNull { it.id == historyEntry?.episodeId } ?: episodes.firstOrNull()
                    }
                    Button(
                        onClick = {
                            if (!userCanWatch) {
                                showPremiumGate = true
                            } else if (firstOrResumeEp != null) {
                                val resumeSec = if (historyEntry?.episodeId == firstOrResumeEp.id) historyEntry.progressSeconds else 0L
                                onPlayEpisode(series, firstOrResumeEp, episodes, resumeSec)
                            }
                        },
                        enabled = firstOrResumeEp != null || !userCanWatch,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("series_play_button")
                    ) {
                        Icon(if (userCanWatch) Icons.Rounded.PlayArrow else Icons.Rounded.Lock, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (userCanWatch) strings.watchNow else strings.upgradeToPremium)
                    }
                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("series_watchlist_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isSaved) RoyalGold else MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSaved) strings.addedToList else strings.myList)
                    }
                }

                Spacer(Modifier.height(18.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(seasonNumbers) { seasonNum ->
                        FilterChip(
                            selected = selectedSeason == seasonNum,
                            onClick = { selectedSeason = seasonNum },
                            label = { Text("${strings.seasonPrefix} $seasonNum") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CinemaCrimson,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${strings.episodes} (${seasonEpisodes.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        if (episodesState is UiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().height(120.dp)) { LoadingScreenBox() }
            }
        } else if (seasonEpisodes.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Episodes Published Yet",
                    subtitle = "Administrators can publish episodes for Season $selectedSeason from Admin Studio.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(seasonEpisodes, key = { it.id }) { ep ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            if (userCanWatch) {
                                val resumeSec = if (historyEntry?.episodeId == ep.id) historyEntry.progressSeconds else 0L
                                onPlayEpisode(series, ep, episodes, resumeSec)
                            } else {
                                showPremiumGate = true
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(126.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElevatedSlate)
                        ) {
                            PosterArtwork(
                                imageUrl = ep.thumbnailUrl.ifBlank { series.backdropUrl },
                                contentDescription = ep.title,
                                fallbackGenre = series.genre,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack.copy(alpha = 0.72f))
                            ) {
                                Icon(
                                    imageVector = if (userCanWatch) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                    contentDescription = "Play episode",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.episodePrefix} ${ep.episodeNumber} • ${ep.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ep.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${ep.durationMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumRequiredDialog(
    strings: OttStrings,
    onUpgrade: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetCharcoal,
        title = { Text(strings.premiumGateTitle, color = RoyalGold) },
        text = { Text(strings.premiumGateBody, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            Button(
                onClick = onUpgrade,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack)
            ) {
                Text(strings.upgradeToPremium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
