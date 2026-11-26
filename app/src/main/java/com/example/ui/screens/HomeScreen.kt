package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdvertisementConfig
import com.example.data.model.AppSettings
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.Movie
import com.example.data.model.Series
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.preferences.OttStrings
import com.example.ui.components.AdSlotBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.HeroShowcaseCard
import com.example.ui.components.LoadingScreenBox
import com.example.ui.components.OttPosterCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold

@Composable
fun HomeScreen(
    strings: OttStrings,
    userProfile: UserProfile?,
    userRole: UserRole,
    appSettings: AppSettings,
    moviesState: UiState<List<Movie>>,
    seriesState: UiState<List<Series>>,
    bannersState: UiState<List<Banner>>,
    categoriesState: UiState<List<Category>>,
    historyState: UiState<List<WatchHistoryEntry>>,
    watchlistState: UiState<List<WatchlistEntry>>,
    adsState: UiState<List<AdvertisementConfig>>,
    onOpenMovie: (String) -> Unit,
    onOpenSeries: (String) -> Unit,
    onPlayMovie: (Movie) -> Unit,
    onToggleWatchlist: (String, ContentType, String, String?, String?, Long?, Boolean, Boolean) -> Unit,
    onOpenSearchMovies: () -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    onInitializeStarterCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val movies = (moviesState as? UiState.Success)?.data.orEmpty()
        .filter { it.status == ContentStatus.PUBLISHED.name }
    val series = (seriesState as? UiState.Success)?.data.orEmpty()
        .filter { it.status == ContentStatus.PUBLISHED.name }
    val banners = (bannersState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val history = (historyState as? UiState.Success)?.data.orEmpty()
    val watchlistIds = ((watchlistState as? UiState.Success)?.data.orEmpty()).map { it.contentId }.toSet()
    val activeBannerAd = ((adsState as? UiState.Success)?.data.orEmpty())
        .firstOrNull { it.enabled && it.placement == "HOME_BANNER" }

    val isLoading = moviesState is UiState.Loading && seriesState is UiState.Loading

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_icon_1795701421744),
                        contentDescription = "NatakBox OTT",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.brandName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = appSettings.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (userProfile?.isPremiumActive != true) {
                        Surface(
                            color = RoyalGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenSubscriptions)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "Premium",
                                    tint = RoyalGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("PRO", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSearchMovies,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = strings.notifications)
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    LoadingScreenBox()
                }
            }
        } else if (moviesState is UiState.Error) {
            item {
                ErrorRetryCard(
                    message = moviesState.message,
                    retryLabel = strings.retry,
                    onRetry = { },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else if (movies.isEmpty() && series.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noResultsTitle,
                    subtitle = strings.noResultsSubtitle,
                    actionLabel = if (userRole != UserRole.USER) "Initialize Starter Catalog" else null,
                    onAction = if (userRole != UserRole.USER) onInitializeStarterCatalog else null,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            // Featured Hero Carousel
            item {
                val heroItems = if (banners.isNotEmpty()) banners else movies.filter { it.featured }.take(3).map {
                    Banner(
                        id = it.id,
                        title = it.title,
                        subtitle = "${it.genre} • ${it.language} • ${it.releaseYear}",
                        imageUrl = it.backdropUrl.ifBlank { it.posterUrl },
                        targetContentId = it.id,
                        targetContentType = ContentType.MOVIE.name
                    )
                }
                if (heroItems.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { heroItems.size })
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp
                        ) { page ->
                            val banner = heroItems[page]
                            val isSaved = watchlistIds.contains(banner.targetContentId)
                            val matchedMovie = movies.firstOrNull { it.id == banner.targetContentId }
                            val matchedSeries = series.firstOrNull { it.id == banner.targetContentId }
                            HeroShowcaseCard(
                                title = banner.title,
                                subtitle = banner.subtitle,
                                imageUrl = banner.imageUrl,
                                isPremium = matchedMovie?.premiumOnly ?: matchedSeries?.premiumOnly ?: false,
                                isSaved = isSaved,
                                watchLabel = strings.watchNow,
                                myListLabel = strings.myList,
                                addedLabel = strings.addedToList,
                                onWatchClick = {
                                    if (banner.targetContentType == ContentType.SERIES.name) {
                                        onOpenSeries(banner.targetContentId)
                                    } else if (matchedMovie != null) {
                                        onPlayMovie(matchedMovie)
                                    } else {
                                        onOpenMovie(banner.targetContentId)
                                    }
                                },
                                onToggleWatchlist = {
                                    val cType = ContentType.fromRaw(banner.targetContentType)
                                    onToggleWatchlist(
                                        banner.targetContentId,
                                        cType,
                                        banner.title,
                                        banner.imageUrl,
                                        matchedMovie?.genre ?: matchedSeries?.genre,
                                        matchedMovie?.releaseYear ?: matchedSeries?.releaseYear,
                                        matchedMovie?.premiumOnly ?: matchedSeries?.premiumOnly ?: false,
                                        isSaved
                                    )
                                }
                            )
                        }
                        if (heroItems.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(heroItems.size) { index ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (pagerState.currentPage == index) 18.dp else 6.dp, 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (pagerState.currentPage == index) CinemaCrimson
                                                else ElevatedSlate
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Continue Watching
            if (history.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = strings.continueWatching)
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(history, key = { it.contentId }) { entry ->
                            val subtitle = if (entry.seasonNumber != null && entry.episodeNumber != null) {
                                "S${entry.seasonNumber} E${entry.episodeNumber}"
                            } else {
                                "${(entry.progressSeconds / 60)}m / ${(entry.durationSeconds / 60).coerceAtLeast(1)}m"
                            }
                            OttPosterCard(
                                title = entry.title,
                                subtitle = subtitle,
                                imageUrl = entry.posterUrl,
                                genre = "",
                                rating = null,
                                isPremium = false,
                                progressFraction = entry.progressFraction,
                                onClick = {
                                    if (entry.contentType == ContentType.SERIES.name) {
                                        onOpenSeries(entry.contentId)
                                    } else {
                                        onOpenMovie(entry.contentId)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Genre Collections Pills
            if (categories.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = strings.genreCollections)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            val label = if (userProfile?.preferredLanguage == "hi" && !cat.nameHi.isNullOrBlank()) {
                                cat.nameHi
                            } else cat.name
                            AssistChip(
                                onClick = { onOpenGenre(cat.name) },
                                label = { Text(label) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ElevatedSlate,
                                    labelColor = MaterialTheme.colorScheme.onBackground
                                )
                            )
                        }
                    }
                }
            }

            // Trending Movies
            val trendingMovies = movies.filter { it.trending }.ifEmpty { movies }
            if (trendingMovies.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = strings.trendingNow,
                        actionLabel = strings.navMovies,
                        onActionClick = onOpenSearchMovies
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(trendingMovies, key = { it.id }) { movie ->
                            OttPosterCard(
                                title = movie.title,
                                subtitle = "${movie.genre} • ${movie.language}",
                                imageUrl = movie.posterUrl,
                                genre = movie.genre,
                                rating = movie.rating,
                                isPremium = movie.premiumOnly,
                                onClick = { onOpenMovie(movie.id) }
                            )
                        }
                    }
                }
            }

            // Ad Banner Slot for Free Plan Users when Ads are Enabled
            if (appSettings.adsEnabled && activeBannerAd != null &&
                (userProfile?.isPremiumActive != true || !activeBannerAd.adFreeForPremium)
            ) {
                item {
                    AdSlotBanner(
                        adConfig = activeBannerAd,
                        sponsoredLabel = strings.sponsoredAdLabel,
                        onUpgradeClick = onOpenSubscriptions,
                        upgradeLabel = strings.upgradeToPremium
                    )
                }
            }

            // New Web Series
            if (series.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = strings.newWebSeries)
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(series, key = { it.id }) { item ->
                            OttPosterCard(
                                title = item.title,
                                subtitle = "${item.totalSeasons} ${strings.seasons} • ${item.language}",
                                imageUrl = item.posterUrl,
                                genre = item.genre,
                                rating = item.rating,
                                isPremium = item.premiumOnly,
                                onClick = { onOpenSeries(item.id) }
                            )
                        }
                    }
                }
            }

            // Top Rated & Popular
            val topRated = movies.sortedByDescending { it.rating }
            if (topRated.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = strings.topRated)
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(topRated, key = { "top_${it.id}" }) { movie ->
                            OttPosterCard(
                                title = movie.title,
                                subtitle = "${movie.durationMinutes}m • ${movie.ageRating}",
                                imageUrl = movie.posterUrl,
                                genre = movie.genre,
                                rating = movie.rating,
                                isPremium = movie.premiumOnly,
                                onClick = { onOpenMovie(movie.id) }
                            )
                        }
                    }
                }
            }

            // Quick Admin Studio banner if user is Admin / Super Admin
            if (userRole != UserRole.USER) {
                item {
                    Surface(
                        color = ElevatedSlate,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAdminStudio)
                            .testTag("home_admin_studio_shortcut")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${userRole.name.replace("_", " ")} ACCESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGold
                                )
                                Text(
                                    text = strings.adminStudio,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Manage movies, series, episodes, ads & users",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
