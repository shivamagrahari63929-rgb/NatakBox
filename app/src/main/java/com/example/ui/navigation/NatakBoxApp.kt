package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.model.ContentType
import com.example.data.model.UiState
import com.example.data.repository.OttCatalogRepository
import com.example.data.repository.UserSessionRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MovieDetailsScreen
import com.example.ui.screens.MoviesCatalogScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeriesCatalogScreen
import com.example.ui.screens.SeriesDetailsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.VelvetCharcoal
import com.example.ui.viewmodel.MainOttViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object MoviesRoute
@Serializable data object SeriesRoute
@Serializable data object MyListRoute
@Serializable data object ProfileRoute
@Serializable data class MovieDetailRoute(val movieId: String)
@Serializable data class SeriesDetailRoute(val seriesId: String)
@Serializable data class PlayerRoute(
    val contentId: String,
    val contentType: String,
    val title: String,
    val posterUrl: String,
    val streamUrl: String,
    val startPositionSeconds: Long,
    val episodeId: String = ""
)
@Serializable data object SubscriptionsRoute
@Serializable data object NotificationsRoute
@Serializable data object AdminStudioRoute

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun NatakBoxRoot(widthSizeClass: WindowWidthSizeClass) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedOttApp(
                currentUserId = user.uid,
                widthSizeClass = widthSizeClass
            )
        }
    }
}

@Composable
private fun AuthenticatedOttApp(
    currentUserId: String,
    widthSizeClass: WindowWidthSizeClass
) {
    val vm: MainOttViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainOttViewModel(
                    catalogRepo = OttCatalogRepository(db),
                    sessionRepo = UserSessionRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val strings by vm.strings.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val userRole by vm.userRole.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val moviesState by vm.moviesState.collectAsStateWithLifecycle()
    val seriesState by vm.seriesState.collectAsStateWithLifecycle()
    val bannersState by vm.bannersState.collectAsStateWithLifecycle()
    val categoriesState by vm.categoriesState.collectAsStateWithLifecycle()
    val adsState by vm.advertisementsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val historyState by vm.watchHistoryState.collectAsStateWithLifecycle()
    val watchlistState by vm.watchlistState.collectAsStateWithLifecycle()
    val subscriptionsState by vm.subscriptionsState.collectAsStateWithLifecycle()
    val paymentsState by vm.paymentsState.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
    val adminListState by vm.adminListState.collectAsStateWithLifecycle()
    val adminEpisodesState by vm.adminEpisodesState.collectAsStateWithLifecycle()
    val uploadProgress by vm.uploadProgress.collectAsStateWithLifecycle()

    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedLanguage by vm.selectedLanguageFilter.collectAsStateWithLifecycle()
    val selectedGenre by vm.selectedGenreFilter.collectAsStateWithLifecycle()
    val selectedAccess by vm.selectedAccessFilter.collectAsStateWithLifecycle()

    val topDestinations = remember(strings) {
        listOf(
            TopLevelDestination(HomeRoute, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            TopLevelDestination(MoviesRoute, strings.navMovies, Icons.Rounded.Movie, Icons.Outlined.Movie),
            TopLevelDestination(SeriesRoute, strings.navSeries, Icons.Rounded.Tv, Icons.Outlined.Tv),
            TopLevelDestination(MyListRoute, strings.navMyList, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
            TopLevelDestination(ProfileRoute, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isPlayerRoute = currentDestination?.hasRoute<PlayerRoute>() == true
    val showTopLevelNav = !isPlayerRoute && topDestinations.any { dest ->
        currentDestination?.hasRoute(dest.route::class) == true
    }
    val useNavRail = showTopLevelNav && widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showTopLevelNav && !useNavRail) {
                NavigationBar(
                    containerColor = VelvetCharcoal,
                    contentColor = Color.White
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = CinemaCrimson,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = VelvetCharcoal,
                    contentColor = Color.White
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                indicatorColor = CinemaCrimson,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(navController = navController, startDestination = HomeRoute) {
                    composable<HomeRoute> {
                        HomeScreen(
                            strings = strings,
                            userProfile = userProfile,
                            userRole = userRole,
                            appSettings = appSettings,
                            moviesState = moviesState,
                            seriesState = seriesState,
                            bannersState = bannersState,
                            categoriesState = categoriesState,
                            historyState = historyState,
                            watchlistState = watchlistState,
                            adsState = adsState,
                            onOpenMovie = { navController.navigate(MovieDetailRoute(it)) },
                            onOpenSeries = { navController.navigate(SeriesDetailRoute(it)) },
                            onPlayMovie = { movie ->
                                if (movie.premiumOnly && userProfile?.isPremiumActive != true) {
                                    navController.navigate(MovieDetailRoute(movie.id))
                                } else {
                                    navController.navigate(
                                        PlayerRoute(
                                            contentId = movie.id,
                                            contentType = ContentType.MOVIE.name,
                                            title = movie.title,
                                            posterUrl = movie.posterUrl,
                                            streamUrl = movie.streamUrl,
                                            startPositionSeconds = 0L
                                        )
                                    )
                                }
                            },
                            onToggleWatchlist = vm::toggleWatchlist,
                            onOpenSearchMovies = { navigateTopLevel(MoviesRoute) },
                            onOpenGenre = { genre ->
                                vm.updateGenreFilter(genre)
                                navigateTopLevel(MoviesRoute)
                            },
                            onOpenNotifications = { navController.navigate(NotificationsRoute) },
                            onOpenSubscriptions = { navController.navigate(SubscriptionsRoute) },
                            onOpenAdminStudio = { navController.navigate(AdminStudioRoute) },
                            onInitializeStarterCatalog = vm::initializeStarterCatalog
                        )
                    }

                    composable<MoviesRoute> {
                        MoviesCatalogScreen(
                            strings = strings,
                            moviesState = moviesState,
                            searchQuery = searchQuery,
                            selectedLanguage = selectedLanguage,
                            selectedGenre = selectedGenre,
                            selectedAccess = selectedAccess,
                            onSearchChange = vm::updateSearchQuery,
                            onLanguageChange = vm::updateLanguageFilter,
                            onGenreChange = vm::updateGenreFilter,
                            onAccessChange = vm::updateAccessFilter,
                            onClearFilters = vm::clearFilters,
                            onOpenMovie = { navController.navigate(MovieDetailRoute(it)) }
                        )
                    }

                    composable<SeriesRoute> {
                        SeriesCatalogScreen(
                            strings = strings,
                            seriesState = seriesState,
                            searchQuery = searchQuery,
                            selectedLanguage = selectedLanguage,
                            selectedGenre = selectedGenre,
                            selectedAccess = selectedAccess,
                            onSearchChange = vm::updateSearchQuery,
                            onLanguageChange = vm::updateLanguageFilter,
                            onGenreChange = vm::updateGenreFilter,
                            onAccessChange = vm::updateAccessFilter,
                            onClearFilters = vm::clearFilters,
                            onOpenSeries = { navController.navigate(SeriesDetailRoute(it)) }
                        )
                    }

                    composable<MyListRoute> {
                        MyListScreen(
                            strings = strings,
                            watchlistState = watchlistState,
                            historyState = historyState,
                            onOpenMovie = { navController.navigate(MovieDetailRoute(it)) },
                            onOpenSeries = { navController.navigate(SeriesDetailRoute(it)) },
                            onRemoveWatchlist = { entry ->
                                vm.toggleWatchlist(
                                    entry.contentId,
                                    ContentType.fromRaw(entry.contentType),
                                    entry.title,
                                    entry.posterUrl,
                                    entry.genre,
                                    entry.releaseYear,
                                    entry.premiumOnly,
                                    currentlySaved = true
                                )
                            },
                            onRemoveHistory = vm::removeHistoryItem
                        )
                    }

                    composable<ProfileRoute> {
                        ProfileScreen(
                            strings = strings,
                            userProfile = userProfile,
                            userRole = userRole,
                            appSettings = appSettings,
                            onSetLanguage = vm::setLanguage,
                            onUpdateDisplayName = vm::updateDisplayName,
                            onOpenSubscriptions = { navController.navigate(SubscriptionsRoute) },
                            onOpenNotifications = { navController.navigate(NotificationsRoute) },
                            onOpenAdminStudio = { navController.navigate(AdminStudioRoute) }
                        )
                    }

                    composable<MovieDetailRoute> { entry ->
                        val args = entry.toRoute<MovieDetailRoute>()
                        val movies = (moviesState as? UiState.Success)?.data.orEmpty()
                        val movie = movies.firstOrNull { it.id == args.movieId }
                        val saved = ((watchlistState as? UiState.Success)?.data.orEmpty()).any { it.contentId == args.movieId }
                        val hist = ((historyState as? UiState.Success)?.data.orEmpty()).firstOrNull { it.contentId == args.movieId }
                        val nativeAd = ((adsState as? UiState.Success)?.data.orEmpty()).firstOrNull { it.enabled && it.placement != "PRE_ROLL_INTERSTITIAL" }

                        MovieDetailsScreen(
                            movie = movie,
                            strings = strings,
                            userProfile = userProfile,
                            appSettings = appSettings,
                            nativeAd = nativeAd,
                            isSaved = saved,
                            historyEntry = hist,
                            onBack = { navController.popBackStack() },
                            onPlayMovie = { m, resumeSec ->
                                navController.navigate(
                                    PlayerRoute(
                                        contentId = m.id,
                                        contentType = ContentType.MOVIE.name,
                                        title = m.title,
                                        posterUrl = m.posterUrl,
                                        streamUrl = m.streamUrl,
                                        startPositionSeconds = resumeSec
                                    )
                                )
                            },
                            onPlayTrailer = { m ->
                                val trailer = m.trailerUrl ?: m.streamUrl
                                navController.navigate(
                                    PlayerRoute(
                                        contentId = m.id,
                                        contentType = ContentType.MOVIE.name,
                                        title = "${m.title} (Trailer)",
                                        posterUrl = m.posterUrl,
                                        streamUrl = trailer,
                                        startPositionSeconds = 0L
                                    )
                                )
                            },
                            onToggleWatchlist = {
                                if (movie != null) {
                                    vm.toggleWatchlist(
                                        movie.id,
                                        ContentType.MOVIE,
                                        movie.title,
                                        movie.posterUrl,
                                        movie.genre,
                                        movie.releaseYear,
                                        movie.premiumOnly,
                                        saved
                                    )
                                }
                            },
                            onOpenSubscriptions = { navController.navigate(SubscriptionsRoute) }
                        )
                    }

                    composable<SeriesDetailRoute> { entry ->
                        val args = entry.toRoute<SeriesDetailRoute>()
                        val allSeries = (seriesState as? UiState.Success)?.data.orEmpty()
                        val series = allSeries.firstOrNull { it.id == args.seriesId }
                        val episodesFlow = remember(args.seriesId) { vm.observeSeriesEpisodes(args.seriesId) }
                        val episodesState by episodesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                        val saved = ((watchlistState as? UiState.Success)?.data.orEmpty()).any { it.contentId == args.seriesId }
                        val hist = ((historyState as? UiState.Success)?.data.orEmpty()).firstOrNull { it.contentId == args.seriesId }

                        SeriesDetailsScreen(
                            series = series,
                            episodesState = episodesState,
                            strings = strings,
                            userProfile = userProfile,
                            isSaved = saved,
                            historyEntry = hist,
                            onBack = { navController.popBackStack() },
                            onPlayEpisode = { ser, ep, _, resumeSec ->
                                navController.navigate(
                                    PlayerRoute(
                                        contentId = ser.id,
                                        contentType = ContentType.SERIES.name,
                                        title = ser.title,
                                        posterUrl = ser.posterUrl,
                                        streamUrl = ep.streamUrl,
                                        startPositionSeconds = resumeSec,
                                        episodeId = ep.id
                                    )
                                )
                            },
                            onToggleWatchlist = {
                                if (series != null) {
                                    vm.toggleWatchlist(
                                        series.id,
                                        ContentType.SERIES,
                                        series.title,
                                        series.posterUrl,
                                        series.genre,
                                        series.releaseYear,
                                        series.premiumOnly,
                                        saved
                                    )
                                }
                            },
                            onOpenSubscriptions = { navController.navigate(SubscriptionsRoute) }
                        )
                    }

                    composable<PlayerRoute> { entry ->
                        val args = entry.toRoute<PlayerRoute>()
                        val seriesEpisodesFlow = remember(args.contentId, args.contentType) {
                            if (args.contentType == ContentType.SERIES.name) vm.observeSeriesEpisodes(args.contentId)
                            else null
                        }
                        val epState = seriesEpisodesFlow?.collectAsStateWithLifecycle(initialValue = UiState.Loading)?.value
                        val episodes = (epState as? UiState.Success)?.data.orEmpty()

                        VideoPlayerScreen(
                            contentId = args.contentId,
                            contentType = ContentType.fromRaw(args.contentType),
                            title = args.title,
                            posterUrl = args.posterUrl.takeIf { it.isNotBlank() },
                            streamUrl = args.streamUrl,
                            startPositionSeconds = args.startPositionSeconds,
                            episodes = episodes,
                            initialEpisodeId = args.episodeId.takeIf { it.isNotBlank() },
                            strings = strings,
                            onSyncProgress = vm::syncPlaybackProgress,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<SubscriptionsRoute> {
                        SubscriptionScreen(
                            strings = strings,
                            userProfile = userProfile,
                            subscriptionsState = subscriptionsState,
                            paymentsState = paymentsState,
                            onBack = { navController.popBackStack() },
                            onNotify = vm::notifyMessage
                        )
                    }

                    composable<NotificationsRoute> {
                        NotificationsScreen(
                            strings = strings,
                            notificationsState = notificationsState,
                            preferredLanguage = userProfile?.preferredLanguage ?: "en",
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AdminStudioRoute> {
                        AdminDashboardScreen(
                            userRole = userRole,
                            moviesState = moviesState,
                            seriesState = seriesState,
                            episodesState = adminEpisodesState,
                            categoriesState = categoriesState,
                            bannersState = bannersState,
                            adsState = adsState,
                            usersState = adminUsersState,
                            adminsState = adminListState,
                            appSettings = appSettings,
                            uploadProgress = uploadProgress,
                            onUploadMedia = vm::startGalleryUpload,
                            onCancelUpload = vm::cancelGalleryUpload,
                            onClearUploadState = vm::clearUploadState,
                            onBack = { navController.popBackStack() },
                            onInitializeStarterCatalog = vm::initializeStarterCatalog,
                            onSaveMovie = vm::saveMovie,
                            onToggleMovieStatus = vm::toggleMovieStatus,
                            onDeleteMovie = vm::deleteMovie,
                            onSaveSeries = vm::saveSeries,
                            onDeleteSeries = vm::deleteSeries,
                            onSaveEpisode = vm::saveEpisode,
                            onDeleteEpisode = vm::deleteEpisode,
                            onSaveCategory = vm::saveCategory,
                            onSaveBanner = vm::saveBanner,
                            onSaveAd = vm::saveAdvertisement,
                            onSaveSettings = vm::saveAppSettings,
                            onPublishNotification = vm::publishNotification,
                            onGrantAdminRole = vm::grantAdminRole,
                            onAdminSetSubscription = vm::adminSetSubscription
                        )
                    }
                }
            }
        }
    }
}
