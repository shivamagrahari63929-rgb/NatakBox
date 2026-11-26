package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.firebase.MediaUploadFolder
import com.example.data.firebase.UploadProgressState
import com.example.data.firebase.UploadedMediaResult
import com.example.data.model.AdminRecord
import com.example.data.model.AdvertisementConfig
import com.example.data.model.AppSettings
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.ContentStatus
import com.example.data.model.Episode
import com.example.data.model.Movie
import com.example.data.model.NotificationItem
import com.example.data.model.Series
import com.example.data.model.SubscriptionTier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal

@Composable
fun AdminDashboardScreen(
    userRole: UserRole,
    moviesState: UiState<List<Movie>>,
    seriesState: UiState<List<Series>>,
    episodesState: UiState<List<Episode>>,
    categoriesState: UiState<List<Category>>,
    bannersState: UiState<List<Banner>>,
    adsState: UiState<List<AdvertisementConfig>>,
    usersState: UiState<List<UserProfile>>,
    adminsState: UiState<List<AdminRecord>>,
    appSettings: AppSettings,
    uploadProgress: UploadProgressState,
    onUploadMedia: (Context, Uri, MediaUploadFolder, (UploadedMediaResult) -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onClearUploadState: () -> Unit,
    onBack: () -> Unit,
    onInitializeStarterCatalog: () -> Unit,
    onSaveMovie: (Movie) -> Unit,
    onToggleMovieStatus: (String, ContentStatus) -> Unit,
    onDeleteMovie: (String) -> Unit,
    onSaveSeries: (Series) -> Unit,
    onDeleteSeries: (String) -> Unit,
    onSaveEpisode: (Episode) -> Unit,
    onDeleteEpisode: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onSaveBanner: (Banner) -> Unit,
    onSaveAd: (AdvertisementConfig) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onPublishNotification: (NotificationItem) -> Unit,
    onGrantAdminRole: (String, String, String, UserRole) -> Unit,
    onAdminSetSubscription: (String, SubscriptionTier) -> Unit,
    modifier: Modifier = Modifier
) {
    val movies = (moviesState as? UiState.Success)?.data.orEmpty()
    val series = (seriesState as? UiState.Success)?.data.orEmpty()
    val episodes = (episodesState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val banners = (bannersState as? UiState.Success)?.data.orEmpty()
    val ads = (adsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val admins = (adminsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Movies", "Series", "Catalog & Ads", "Users & RBAC")

    var editingMovie by remember { mutableStateOf<Movie?>(null) }
    var pickedGalleryVideoUri by remember { mutableStateOf<Uri?>(null) }
    var showMovieDialog by remember { mutableStateOf(false) }
    var editingSeries by remember { mutableStateOf<Series?>(null) }
    var showSeriesDialog by remember { mutableStateOf(false) }
    var episodeTargetSeriesId by remember { mutableStateOf<String?>(null) }
    var editingEpisode by remember { mutableStateOf<Episode?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showBannerDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var pendingDeleteConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val directMovieGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            editingMovie = null
            pickedGalleryVideoUri = uri
            showMovieDialog = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("Admin Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(userRole.name.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                }
            }
            OutlinedButton(onClick = { showNotificationDialog = true }) {
                Text("Broadcast")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(tabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CinemaCrimson,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("Users", users.size.toString(), RoyalGold, Modifier.weight(1f))
                            KpiCard("Movies", movies.size.toString(), CinemaCrimson, Modifier.weight(1f))
                            KpiCard("Series", series.size.toString(), EmeraldSuccess, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiCard("Episodes", episodes.size.toString(), Color.White, Modifier.weight(1f))
                            KpiCard("Premium Users", users.count { it.isPremiumActive }.toString(), RoyalGold, Modifier.weight(1f))
                            KpiCard("Total Views", movies.sumOf { it.viewCount }.toString(), EmeraldSuccess, Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Quick Catalog Setup", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Seed starter Movies, Web Series, Episodes, Categories, Banners, Ad Config, and App Settings directly into Firestore.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = onInitializeStarterCatalog,
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Initialize Starter Catalog")
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, CinemaCrimson.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Upload Movie From Gallery", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Pick a movie video and poster directly from your phone gallery to upload to NatakBox Storage and publish.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        directMovieGalleryLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Select Movie from Gallery")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    directMovieGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_upload_gallery_movie_button")
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("From Gallery")
                            }
                            OutlinedButton(
                                onClick = {
                                    editingMovie = null
                                    pickedGalleryVideoUri = null
                                    showMovieDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_add_movie_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add URL")
                            }
                        }
                    }
                    items(movies, key = { it.id }) { movie ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(movie.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${movie.genre} • ${movie.language} • ${movie.releaseYear}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        text = movie.status,
                                        color = if (movie.status == ContentStatus.PUBLISHED.name) EmeraldSuccess else RoyalGold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val next = if (movie.status == ContentStatus.PUBLISHED.name) ContentStatus.DRAFT else ContentStatus.PUBLISHED
                                        onToggleMovieStatus(movie.id, next)
                                    }) {
                                        Text(if (movie.status == ContentStatus.PUBLISHED.name) "Unpublish" else "Publish")
                                    }
                                    IconButton(onClick = {
                                        editingMovie = movie
                                        pickedGalleryVideoUri = null
                                        showMovieDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit movie")
                                    }
                                    IconButton(onClick = {
                                        pendingDeleteConfirm = "Delete '${movie.title}' permanently?" to { onDeleteMovie(movie.id) }
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete movie", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Button(
                            onClick = {
                                editingSeries = null
                                showSeriesDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Create Web Series")
                        }
                    }
                    items(series, key = { it.id }) { item ->
                        val serEpisodes = episodes.filter { it.seriesId == item.id }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${serEpisodes.size} Episodes • ${item.language}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(text = item.status, color = if (item.status == ContentStatus.PUBLISHED.name) EmeraldSuccess else RoyalGold)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        editingEpisode = null
                                        episodeTargetSeriesId = item.id
                                    }) {
                                        Text("+ Episode")
                                    }
                                    IconButton(onClick = {
                                        editingSeries = item
                                        showSeriesDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit series")
                                    }
                                    IconButton(onClick = {
                                        pendingDeleteConfirm = "Delete series '${item.title}'?" to { onDeleteSeries(item.id) }
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete series", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                serEpisodes.forEach { ep ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                    ) {
                                        Text(
                                            text = "S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = {
                                            editingEpisode = ep
                                            episodeTargetSeriesId = item.id
                                        }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit episode") }
                                        IconButton(onClick = {
                                            pendingDeleteConfirm = "Delete episode '${ep.title}'?" to { onDeleteEpisode(ep.id) }
                                        }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete episode", tint = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { showCategoryDialog = true }, modifier = Modifier.weight(1f)) {
                                Text("+ Category (${categories.size})")
                            }
                            Button(onClick = { showBannerDialog = true }, modifier = Modifier.weight(1f)) {
                                Text("+ Banner (${banners.size})")
                            }
                        }
                    }
                    item {
                        Text("Advertisements & Monetization", style = MaterialTheme.typography.titleLarge)
                    }
                    items(ads, key = { it.id }) { ad ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ad.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${ad.placement} • Freq: ${ad.frequencyMinutes}m • Ad-Free PRO: ${ad.adFreeForPremium}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = ad.enabled,
                                    onCheckedChange = { enabled -> onSaveAd(ad.copy(enabled = enabled)) }
                                )
                            }
                        }
                    }
                    if (userRole == UserRole.SUPER_ADMIN) {
                        item {
                            var tagline by remember(appSettings.tagline) { mutableStateOf(appSettings.tagline) }
                            var adsEnabled by remember(appSettings.adsEnabled) { mutableStateOf(appSettings.adsEnabled) }
                            var maintenance by remember(appSettings.maintenanceMode) { mutableStateOf(appSettings.maintenanceMode) }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Global App Settings (Super Admin)", style = MaterialTheme.typography.titleLarge)
                                    OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Global Ads Enabled")
                                        Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Maintenance Mode")
                                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                                    }
                                    Button(
                                        onClick = { onSaveSettings(appSettings.copy(tagline = tagline, adsEnabled = adsEnabled, maintenanceMode = maintenance)) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Platform Settings")
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        Text("Administrators (${admins.size})", style = MaterialTheme.typography.titleLarge)
                    }
                    items(users, key = { it.userId }) { user ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VelvetCharcoal),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(text = user.role, color = CinemaCrimson)
                                    StatusPill(text = user.subscriptionStatus, color = RoyalGold)
                                }
                                if (userRole == UserRole.SUPER_ADMIN) {
                                    Spacer(Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            OutlinedButton(onClick = {
                                                val nextRole = if (user.role == UserRole.ADMIN.name) UserRole.USER else UserRole.ADMIN
                                                onGrantAdminRole(user.userId, user.email, user.displayName, nextRole)
                                            }) {
                                                Text(if (user.role == UserRole.ADMIN.name) "Revoke Admin" else "Make Admin")
                                            }
                                        }
                                        item {
                                            OutlinedButton(onClick = {
                                                val nextTier = if (user.isPremiumActive) SubscriptionTier.FREE else SubscriptionTier.PREMIUM_MONTHLY
                                                onAdminSetSubscription(user.userId, nextTier)
                                            }) {
                                                Text(if (user.isPremiumActive) "Set Free" else "Grant Premium")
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

    if (showMovieDialog) {
        MovieEditorDialog(
            initial = editingMovie,
            initialPickedVideoUri = pickedGalleryVideoUri,
            uploadProgress = uploadProgress,
            onUploadMedia = onUploadMedia,
            onCancelUpload = onCancelUpload,
            onClearUploadState = onClearUploadState,
            onSave = onSaveMovie,
            onDismiss = {
                pickedGalleryVideoUri = null
                showMovieDialog = false
            }
        )
    }
    if (showSeriesDialog) {
        SeriesEditorDialog(initial = editingSeries, onSave = onSaveSeries, onDismiss = { showSeriesDialog = false })
    }
    if (episodeTargetSeriesId != null) {
        EpisodeEditorDialog(
            seriesId = episodeTargetSeriesId!!,
            initial = editingEpisode,
            uploadProgress = uploadProgress,
            onUploadMedia = onUploadMedia,
            onCancelUpload = onCancelUpload,
            onClearUploadState = onClearUploadState,
            onSave = onSaveEpisode,
            onDismiss = { episodeTargetSeriesId = null }
        )
    }
    if (showCategoryDialog) {
        CategoryDialog(onSave = onSaveCategory, onDismiss = { showCategoryDialog = false })
    }
    if (showBannerDialog) {
        BannerDialog(movies = movies, series = series, onSave = onSaveBanner, onDismiss = { showBannerDialog = false })
    }
    if (showNotificationDialog) {
        PublishNotificationDialog(onSave = onPublishNotification, onDismiss = { showNotificationDialog = false })
    }
    if (pendingDeleteConfirm != null) {
        val (msg, action) = pendingDeleteConfirm!!
        AlertDialog(
            onDismissRequest = { pendingDeleteConfirm = null },
            containerColor = VelvetCharcoal,
            title = { Text("Confirm Deletion") },
            text = { Text(msg) },
            confirmButton = {
                Button(
                    onClick = {
                        action()
                        pendingDeleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteConfirm = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KpiCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
