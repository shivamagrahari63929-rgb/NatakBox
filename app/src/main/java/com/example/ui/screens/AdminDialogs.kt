package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.firebase.MediaUploadFolder
import com.example.data.firebase.UploadProgressState
import com.example.data.firebase.UploadedMediaResult
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.Episode
import com.example.data.model.Movie
import com.example.data.model.NotificationItem
import com.example.data.model.Series
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal

@Composable
fun MovieEditorDialog(
    initial: Movie?,
    initialPickedVideoUri: Uri? = null,
    uploadProgress: UploadProgressState,
    onUploadMedia: (Context, Uri, MediaUploadFolder, (UploadedMediaResult) -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onClearUploadState: () -> Unit,
    onSave: (Movie) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var streamUrl by remember { mutableStateOf(initial?.streamUrl.orEmpty()) }
    var streamAssetId by remember { mutableStateOf(initial?.streamAssetId.orEmpty()) }
    var posterUrl by remember { mutableStateOf(initial?.posterUrl?.ifBlank { "drawable://thriller" } ?: "drawable://thriller") }
    var backdropUrl by remember { mutableStateOf(initial?.backdropUrl?.ifBlank { "drawable://hero" } ?: "drawable://hero") }
    var genre by remember { mutableStateOf(initial?.genre?.ifBlank { "Thriller" } ?: "Thriller") }
    var language by remember { mutableStateOf(initial?.language?.ifBlank { "Hindi" } ?: "Hindi") }
    var yearStr by remember { mutableStateOf((initial?.releaseYear ?: 2026L).toString()) }
    var durationStr by remember { mutableStateOf((initial?.durationMinutes ?: 120L).toString()) }
    var director by remember { mutableStateOf(initial?.director.orEmpty()) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var trending by remember { mutableStateOf(initial?.trending ?: true) }
    var premiumOnly by remember { mutableStateOf(initial?.premiumOnly ?: false) }
    var status by remember { mutableStateOf(initial?.status ?: ContentStatus.PUBLISHED.name) }
    var uploadedFileLabel by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    fun handleVideoPicked(uri: Uri) {
        formError = null
        onUploadMedia(context, uri, MediaUploadFolder.MOVIES) { uploaded ->
            streamUrl = uploaded.downloadUrl
            streamAssetId = uploaded.storagePath
            uploadedFileLabel = uploaded.displayName
            if (title.isBlank()) {
                title = uploaded.displayName
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .take(120)
            }
            uploaded.detectedDurationMinutes?.let { mins ->
                durationStr = mins.toString()
            }
        }
    }

    LaunchedEffect(initialPickedVideoUri) {
        if (initialPickedVideoUri != null) {
            handleVideoPicked(initialPickedVideoUri)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handleVideoPicked(uri)
        }
    }

    val posterPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            formError = null
            onUploadMedia(context, uri, MediaUploadFolder.POSTERS) { uploaded ->
                posterUrl = uploaded.downloadUrl
            }
        }
    }

    val backdropPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            formError = null
            onUploadMedia(context, uri, MediaUploadFolder.BACKDROPS) { uploaded ->
                backdropUrl = uploaded.downloadUrl
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!uploadProgress.active) {
                onClearUploadState()
                onDismiss()
            }
        },
        containerColor = VelvetCharcoal,
        title = { Text(if (initial == null) "Add / Upload Movie" else "Edit Movie") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                GalleryUploadCard(
                    uploadProgress = uploadProgress,
                    uploadedFileLabel = uploadedFileLabel,
                    videoButtonLabel = if (streamUrl.isBlank()) "Pick Movie from Gallery" else "Replace Video from Gallery",
                    onPickVideo = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onPickPoster = {
                        posterPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickBackdrop = {
                        backdropPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCancelUpload = onCancelUpload
                )

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; formError = null },
                    label = { Text("Movie Title*") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; formError = null },
                    label = { Text("Description*") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it; formError = null },
                    label = { Text("Video URL (Gallery Upload or HLS .m3u8)*") },
                    trailingIcon = {
                        if (streamUrl.isBlank()) {
                            TextButton(onClick = {
                                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                                formError = null
                            }) {
                                Text("Sample", color = RoyalGold)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = posterUrl,
                    onValueChange = { posterUrl = it },
                    label = { Text("Poster URL or drawable://thriller") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backdropUrl,
                    onValueChange = { backdropUrl = it },
                    label = { Text("Backdrop URL or drawable://hero") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = yearStr, onValueChange = { yearStr = it }, label = { Text("Year") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durationStr, onValueChange = { durationStr = it }, label = { Text("Minutes") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = director, onValueChange = { director = it }, label = { Text("Director") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ContentStatus.PUBLISHED.name, ContentStatus.DRAFT.name, ContentStatus.SCHEDULED.name).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured")
                    Checkbox(checked = trending, onCheckedChange = { trending = it })
                    Text("Trending")
                    Checkbox(checked = premiumOnly, onCheckedChange = { premiumOnly = it })
                    Text("Premium")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !uploadProgress.active,
                onClick = {
                    when {
                        title.trim().isEmpty() -> formError = "Please enter a movie title."
                        description.trim().isEmpty() -> formError = "Please enter a short description."
                        streamUrl.trim().isEmpty() -> formError = "Upload a movie from Gallery or enter a stream URL."
                        else -> {
                            onSave(
                                (initial ?: Movie()).copy(
                                    title = title,
                                    description = description,
                                    streamUrl = streamUrl,
                                    streamAssetId = streamAssetId.takeIf { it.isNotBlank() } ?: initial?.streamAssetId,
                                    posterUrl = posterUrl,
                                    backdropUrl = backdropUrl,
                                    genre = genre,
                                    language = language,
                                    releaseYear = yearStr.toLongOrNull() ?: 2026L,
                                    durationMinutes = durationStr.toLongOrNull() ?: 120L,
                                    director = director.takeIf { it.isNotBlank() },
                                    featured = featured,
                                    trending = trending,
                                    premiumOnly = premiumOnly,
                                    status = status
                                )
                            )
                            onClearUploadState()
                            onDismiss()
                        }
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = {
                if (uploadProgress.active) onCancelUpload()
                onClearUploadState()
                onDismiss()
            }) { Text("Cancel") }
        }
    )
}

@Composable
private fun GalleryUploadCard(
    uploadProgress: UploadProgressState,
    uploadedFileLabel: String?,
    videoButtonLabel: String,
    onPickVideo: () -> Unit,
    onPickPoster: () -> Unit,
    onPickBackdrop: (() -> Unit)? = null,
    onCancelUpload: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Direct Gallery Upload",
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalGold
                )
            }

            Button(
                enabled = !uploadProgress.active,
                onClick = onPickVideo,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dialog_pick_gallery_video_button")
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(videoButtonLabel)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = !uploadProgress.active,
                    onClick = onPickPoster,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (onPickBackdrop == null) "Thumbnail" else "Poster")
                }
                if (onPickBackdrop != null) {
                    OutlinedButton(
                        enabled = !uploadProgress.active,
                        onClick = onPickBackdrop,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backdrop")
                    }
                }
            }

            if (uploadProgress.active) {
                val pct = (uploadProgress.fraction * 100f).toInt().coerceIn(0, 100)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Uploading ${uploadProgress.fileName} ($pct%)",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCancelUpload, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel upload", tint = MaterialTheme.colorScheme.error)
                    }
                }
                LinearProgressIndicator(
                    progress = { uploadProgress.fraction },
                    color = RoyalGold,
                    trackColor = ObsidianBlack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            } else if (uploadProgress.errorMessage != null) {
                Text(
                    text = uploadProgress.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (uploadedFileLabel != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Ready: $uploadedFileLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldSuccess
                    )
                }
            }
        }
    }
}

@Composable
fun SeriesEditorDialog(
    initial: Series?,
    onSave: (Series) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var posterUrl by remember { mutableStateOf(initial?.posterUrl?.ifBlank { "drawable://drama" } ?: "drawable://drama") }
    var backdropUrl by remember { mutableStateOf(initial?.backdropUrl?.ifBlank { "drawable://drama" } ?: "drawable://drama") }
    var genre by remember { mutableStateOf(initial?.genre?.ifBlank { "Drama" } ?: "Drama") }
    var language by remember { mutableStateOf(initial?.language?.ifBlank { "Hindi" } ?: "Hindi") }
    var seasonsStr by remember { mutableStateOf((initial?.totalSeasons ?: 1L).toString()) }
    var premiumOnly by remember { mutableStateOf(initial?.premiumOnly ?: false) }
    var status by remember { mutableStateOf(initial?.status ?: ContentStatus.PUBLISHED.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetCharcoal,
        title = { Text(if (initial == null) "Create Web Series" else "Edit Web Series") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Series Title*") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description*") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = posterUrl, onValueChange = { posterUrl = it }, label = { Text("Poster URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = backdropUrl, onValueChange = { backdropUrl = it }, label = { Text("Backdrop URL") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = seasonsStr, onValueChange = { seasonsStr = it }, label = { Text("Total Seasons") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ContentStatus.PUBLISHED.name, ContentStatus.DRAFT.name).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = premiumOnly, onCheckedChange = { premiumOnly = it })
                    Text("Premium Series")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    (initial ?: Series()).copy(
                        title = title,
                        description = description,
                        posterUrl = posterUrl,
                        backdropUrl = backdropUrl,
                        genre = genre,
                        language = language,
                        totalSeasons = seasonsStr.toLongOrNull() ?: 1L,
                        premiumOnly = premiumOnly,
                        status = status
                    )
                )
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun EpisodeEditorDialog(
    seriesId: String,
    initial: Episode?,
    uploadProgress: UploadProgressState,
    onUploadMedia: (Context, Uri, MediaUploadFolder, (UploadedMediaResult) -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onClearUploadState: () -> Unit,
    onSave: (Episode) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var seasonStr by remember { mutableStateOf((initial?.seasonNumber ?: 1L).toString()) }
    var epStr by remember { mutableStateOf((initial?.episodeNumber ?: 1L).toString()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var streamUrl by remember { mutableStateOf(initial?.streamUrl.orEmpty()) }
    var streamAssetId by remember { mutableStateOf(initial?.streamAssetId.orEmpty()) }
    var thumbUrl by remember { mutableStateOf(initial?.thumbnailUrl?.ifBlank { "drawable://hero" } ?: "drawable://hero") }
    var durationStr by remember { mutableStateOf((initial?.durationMinutes ?: 45L).toString()) }
    var status by remember { mutableStateOf(initial?.status ?: ContentStatus.PUBLISHED.name) }
    var uploadedFileLabel by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            formError = null
            onUploadMedia(context, uri, MediaUploadFolder.EPISODES) { uploaded ->
                streamUrl = uploaded.downloadUrl
                streamAssetId = uploaded.storagePath
                uploadedFileLabel = uploaded.displayName
                if (title.isBlank()) {
                    title = uploaded.displayName.substringBeforeLast('.').replace('_', ' ').trim()
                }
                uploaded.detectedDurationMinutes?.let { mins -> durationStr = mins.toString() }
            }
        }
    }

    val thumbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadMedia(context, uri, MediaUploadFolder.POSTERS) { uploaded ->
                thumbUrl = uploaded.downloadUrl
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!uploadProgress.active) {
                onClearUploadState()
                onDismiss()
            }
        },
        containerColor = VelvetCharcoal,
        title = { Text(if (initial == null) "Add Episode" else "Edit Episode") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                GalleryUploadCard(
                    uploadProgress = uploadProgress,
                    uploadedFileLabel = uploadedFileLabel,
                    videoButtonLabel = "Pick Episode Video from Gallery",
                    onPickVideo = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onPickPoster = {
                        thumbPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onCancelUpload = onCancelUpload
                )
                if (formError != null) {
                    Text(formError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = seasonStr, onValueChange = { seasonStr = it }, label = { Text("Season #") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = epStr, onValueChange = { epStr = it }, label = { Text("Episode #") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = title, onValueChange = { title = it; formError = null }, label = { Text("Episode Title*") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description*") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it; formError = null }, label = { Text("Video URL (Gallery Upload or HLS)*") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = thumbUrl, onValueChange = { thumbUrl = it }, label = { Text("Thumbnail URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = durationStr, onValueChange = { durationStr = it }, label = { Text("Duration (min)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ContentStatus.PUBLISHED.name, ContentStatus.DRAFT.name).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !uploadProgress.active,
                onClick = {
                    when {
                        title.trim().isEmpty() -> formError = "Episode title required."
                        streamUrl.trim().isEmpty() -> formError = "Upload video from Gallery or enter stream URL."
                        else -> {
                            onSave(
                                (initial ?: Episode()).copy(
                                    seriesId = seriesId,
                                    seasonNumber = seasonStr.toLongOrNull() ?: 1L,
                                    episodeNumber = epStr.toLongOrNull() ?: 1L,
                                    title = title,
                                    description = description.ifBlank { "Episode $epStr" },
                                    streamUrl = streamUrl,
                                    streamAssetId = streamAssetId.takeIf { it.isNotBlank() } ?: initial?.streamAssetId,
                                    thumbnailUrl = thumbUrl,
                                    durationMinutes = durationStr.toLongOrNull() ?: 45L,
                                    status = status
                                )
                            )
                            onClearUploadState()
                            onDismiss()
                        }
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = {
                if (uploadProgress.active) onCancelUpload()
                onClearUploadState()
                onDismiss()
            }) { Text("Cancel") }
        }
    )
}

@Composable
fun CategoryDialog(onSave: (Category) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var nameHi by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetCharcoal,
        title = { Text("Add Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("Name (Hindi)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(Category(name = name, nameHi = nameHi.takeIf { it.isNotBlank() }))
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BannerDialog(
    movies: List<Movie>,
    series: List<Series>,
    onSave: (Banner) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("drawable://hero") }
    var targetId by remember { mutableStateOf(movies.firstOrNull()?.id ?: series.firstOrNull()?.id.orEmpty()) }
    var targetType by remember { mutableStateOf(if (movies.isNotEmpty()) ContentType.MOVIE.name else ContentType.SERIES.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetCharcoal,
        title = { Text("Add Featured Banner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetId, onValueChange = { targetId = it }, label = { Text("Target Movie/Series ID") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = targetType == ContentType.MOVIE.name, onClick = { targetType = ContentType.MOVIE.name }, label = { Text("Movie") })
                    FilterChip(selected = targetType == ContentType.SERIES.name, onClick = { targetType = ContentType.SERIES.name }, label = { Text("Series") })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && targetId.isNotBlank()) {
                    onSave(
                        Banner(
                            title = title,
                            subtitle = subtitle,
                            imageUrl = imageUrl,
                            targetContentId = targetId,
                            targetContentType = targetType,
                            active = true
                        )
                    )
                    onDismiss()
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PublishNotificationDialog(onSave: (NotificationItem) -> Unit, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("ALL") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VelvetCharcoal,
        title = { Text("Publish Notification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "FREE", "PREMIUM").forEach { aud ->
                        FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && body.isNotBlank()) {
                    onSave(NotificationItem(title = title, body = body, targetAudience = audience, active = true))
                    onDismiss()
                }
            }) { Text("Send") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
