package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ContentType
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.preferences.OttStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LoadingScreenBox
import com.example.ui.components.PosterArtwork
import com.example.ui.components.PremiumBadge
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal

@Composable
fun MyListScreen(
    strings: OttStrings,
    watchlistState: UiState<List<WatchlistEntry>>,
    historyState: UiState<List<WatchHistoryEntry>>,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onRemoveWatchlist: (WatchlistEntry) -> Unit,
    onRemoveHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Text(
            text = strings.navMyList,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = VelvetCharcoal,
            contentColor = Color.White,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = CinemaCrimson
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.watchlistTab) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.historyTab) }
            )
        }

        if (selectedTab == 0) {
            when (watchlistState) {
                is UiState.Loading -> LoadingScreenBox()
                is UiState.Error -> EmptyStateCard(
                    title = "Could not load Watchlist",
                    subtitle = watchlistState.message,
                    modifier = Modifier.padding(16.dp)
                )
                is UiState.Success -> {
                    if (watchlistState.data.isEmpty()) {
                        EmptyStateCard(
                            title = strings.emptyWatchlistTitle,
                            subtitle = strings.emptyWatchlistSubtitle,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(watchlistState.data, key = { it.contentId }) { item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (item.contentType == ContentType.SERIES.name) onOpenSeries(item.contentId)
                                            else onOpenMovie(item.contentId)
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        PosterArtwork(
                                            imageUrl = item.posterUrl,
                                            contentDescription = item.title,
                                            fallbackGenre = item.genre.orEmpty(),
                                            modifier = Modifier
                                                .width(72.dp)
                                                .height(98.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (item.premiumOnly) {
                                                PremiumBadge()
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOfNotNull(item.contentType, item.genre, item.releaseYear?.toString()).joinToString(" • "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onRemoveWatchlist(item) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from watchlist")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (historyState) {
                is UiState.Loading -> LoadingScreenBox()
                is UiState.Error -> EmptyStateCard(
                    title = "Could not load Watch History",
                    subtitle = historyState.message,
                    modifier = Modifier.padding(16.dp)
                )
                is UiState.Success -> {
                    if (historyState.data.isEmpty()) {
                        EmptyStateCard(
                            title = strings.emptyHistoryTitle,
                            subtitle = strings.emptyHistorySubtitle,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(historyState.data, key = { it.contentId }) { entry ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (entry.contentType == ContentType.SERIES.name) onOpenSeries(entry.contentId)
                                            else onOpenMovie(entry.contentId)
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        PosterArtwork(
                                            imageUrl = entry.posterUrl,
                                            contentDescription = entry.title,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .height(98.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            val subtitle = if (entry.seasonNumber != null && entry.episodeNumber != null) {
                                                "S${entry.seasonNumber} E${entry.episodeNumber} • ${entry.progressSeconds / 60}m watched"
                                            } else {
                                                "${entry.progressSeconds / 60}m / ${(entry.durationSeconds / 60).coerceAtLeast(1)}m"
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = RoyalGold
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            LinearProgressIndicator(
                                                progress = { entry.progressFraction },
                                                color = CinemaCrimson,
                                                modifier = Modifier.fillMaxWidth().height(4.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            if (entry.contentType == ContentType.SERIES.name) onOpenSeries(entry.contentId)
                                            else onOpenMovie(entry.contentId)
                                        }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = CinemaCrimson)
                                        }
                                        IconButton(onClick = { onRemoveHistory(entry.contentId) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove history")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
