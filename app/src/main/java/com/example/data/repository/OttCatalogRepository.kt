package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdvertisementConfig
import com.example.data.model.AppSettings
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.Episode
import com.example.data.model.Movie
import com.example.data.model.NotificationItem
import com.example.data.model.Series
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OttCatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required to access NatakBox catalog.")
    }

    fun observeMovies(includeAllForAdmin: Boolean): Flow<List<Movie>> {
        val query = if (includeAllForAdmin) {
            db.collection("movies")
        } else {
            db.collection("movies").whereEqualTo("status", ContentStatus.PUBLISHED.name)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(Movie::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.releaseYear }
        }
    }

    fun observeSeries(includeAllForAdmin: Boolean): Flow<List<Series>> {
        val query = if (includeAllForAdmin) {
            db.collection("series")
        } else {
            db.collection("series").whereEqualTo("status", ContentStatus.PUBLISHED.name)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(Series::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.releaseYear }
        }
    }

    fun observeEpisodesForSeries(seriesId: String, includeAllForAdmin: Boolean): Flow<List<Episode>> {
        val query = if (includeAllForAdmin) {
            db.collection("episodes").whereEqualTo("seriesId", seriesId)
        } else {
            db.collection("episodes")
                .whereEqualTo("seriesId", seriesId)
                .whereEqualTo("status", ContentStatus.PUBLISHED.name)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(Episode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<Episode> { it.seasonNumber }.thenBy { it.episodeNumber })
        }
    }

    fun observeAllEpisodesForAdmin(): Flow<List<Episode>> {
        return db.collection("episodes").snapshots().map { snapshot ->
            snapshot.toObjects(Episode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy<Episode> { it.seriesId }.thenBy { it.seasonNumber }.thenBy { it.episodeNumber })
        }
    }

    fun observeCategories(includeAllForAdmin: Boolean): Flow<List<Category>> {
        val query = if (includeAllForAdmin) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.displayOrder }
        }
    }

    fun observeBanners(includeAllForAdmin: Boolean): Flow<List<Banner>> {
        val query = if (includeAllForAdmin) {
            db.collection("banners")
        } else {
            db.collection("banners").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(Banner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.displayOrder }
        }
    }

    fun observeAdvertisements(includeAllForAdmin: Boolean): Flow<List<AdvertisementConfig>> {
        val query = if (includeAllForAdmin) {
            db.collection("advertisements")
        } else {
            db.collection("advertisements").whereEqualTo("enabled", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(AdvertisementConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAppSettings(): Flow<AppSettings> {
        return db.collection("appSettings").document("global").snapshots().map { snapshot ->
            if (snapshot.exists()) {
                snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings()
            } else {
                AppSettings()
            }
        }
    }

    fun observeNotifications(includeAllForAdmin: Boolean): Flow<List<NotificationItem>> {
        val query = if (includeAllForAdmin) {
            db.collection("notifications")
        } else {
            db.collection("notifications").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    suspend fun saveMovie(movie: Movie): Result<Unit> {
        val isNew = movie.id.isBlank()
        val docRef = if (isNew) db.collection("movies").document() else db.collection("movies").document(movie.id)
        return try {
            requireSignedInUid()
            require(movie.title.trim().isNotEmpty() && movie.title.length <= 160) { "Title must be 1-160 characters." }
            require(movie.description.trim().isNotEmpty() && movie.description.length <= 2000) { "Description required." }
            require(movie.streamUrl.trim().isNotEmpty() && movie.streamUrl.length <= 1000) { "HLS or stream URL required." }

            if (isNew) {
                val payload = mapOf<String, Any?>(
                    "title" to movie.title.trim(),
                    "originalTitle" to movie.originalTitle?.trim()?.takeIf { it.isNotEmpty() },
                    "description" to movie.description.trim(),
                    "posterUrl" to movie.posterUrl.trim(),
                    "backdropUrl" to movie.backdropUrl.trim(),
                    "trailerUrl" to movie.trailerUrl?.trim()?.takeIf { it.isNotEmpty() },
                    "streamUrl" to movie.streamUrl.trim(),
                    "streamAssetId" to movie.streamAssetId?.trim()?.takeIf { it.isNotEmpty() },
                    "releaseYear" to movie.releaseYear.coerceIn(1900L, 2100L),
                    "language" to movie.language.trim().ifEmpty { "Hindi" },
                    "genre" to movie.genre.trim().ifEmpty { "Drama" },
                    "durationMinutes" to movie.durationMinutes.coerceIn(1L, 600L),
                    "ageRating" to movie.ageRating.trim().ifEmpty { "UA 13+" },
                    "director" to movie.director?.trim()?.takeIf { it.isNotEmpty() },
                    "cast" to movie.cast.take(20),
                    "featured" to movie.featured,
                    "trending" to movie.trending,
                    "premiumOnly" to movie.premiumOnly,
                    "rating" to movie.rating.coerceIn(0.0, 10.0),
                    "viewCount" to movie.viewCount.coerceAtLeast(0L),
                    "status" to movie.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf<String, Any?>(
                    "title" to movie.title.trim(),
                    "originalTitle" to movie.originalTitle?.trim()?.takeIf { it.isNotEmpty() },
                    "description" to movie.description.trim(),
                    "posterUrl" to movie.posterUrl.trim(),
                    "backdropUrl" to movie.backdropUrl.trim(),
                    "trailerUrl" to movie.trailerUrl?.trim()?.takeIf { it.isNotEmpty() },
                    "streamUrl" to movie.streamUrl.trim(),
                    "streamAssetId" to movie.streamAssetId?.trim()?.takeIf { it.isNotEmpty() },
                    "releaseYear" to movie.releaseYear.coerceIn(1900L, 2100L),
                    "language" to movie.language.trim().ifEmpty { "Hindi" },
                    "genre" to movie.genre.trim().ifEmpty { "Drama" },
                    "durationMinutes" to movie.durationMinutes.coerceIn(1L, 600L),
                    "ageRating" to movie.ageRating.trim().ifEmpty { "UA 13+" },
                    "director" to movie.director?.trim()?.takeIf { it.isNotEmpty() },
                    "cast" to movie.cast.take(20),
                    "featured" to movie.featured,
                    "trending" to movie.trending,
                    "premiumOnly" to movie.premiumOnly,
                    "rating" to movie.rating.coerceIn(0.0, 10.0),
                    "status" to movie.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleMovieStatus(movieId: String, newStatus: ContentStatus): Result<Unit> {
        val docRef = db.collection("movies").document(movieId)
        return try {
            requireSignedInUid()
            docRef.update(mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMovie(movieId: String): Result<Unit> {
        val docRef = db.collection("movies").document(movieId)
        return try {
            requireSignedInUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSeries(series: Series): Result<Unit> {
        val isNew = series.id.isBlank()
        val docRef = if (isNew) db.collection("series").document() else db.collection("series").document(series.id)
        return try {
            requireSignedInUid()
            require(series.title.trim().isNotEmpty() && series.title.length <= 160) { "Series title required." }
            require(series.description.trim().isNotEmpty() && series.description.length <= 2000) { "Description required." }

            if (isNew) {
                val payload = mapOf<String, Any?>(
                    "title" to series.title.trim(),
                    "description" to series.description.trim(),
                    "posterUrl" to series.posterUrl.trim(),
                    "backdropUrl" to series.backdropUrl.trim(),
                    "trailerUrl" to series.trailerUrl?.trim()?.takeIf { it.isNotEmpty() },
                    "genre" to series.genre.trim().ifEmpty { "Drama" },
                    "language" to series.language.trim().ifEmpty { "Hindi" },
                    "releaseYear" to series.releaseYear.coerceIn(1900L, 2100L),
                    "ageRating" to (series.ageRating?.trim()?.ifEmpty { "UA 16+" } ?: "UA 16+"),
                    "director" to series.director?.trim()?.takeIf { it.isNotEmpty() },
                    "cast" to series.cast.take(20),
                    "totalSeasons" to series.totalSeasons.coerceIn(1L, 50L),
                    "featured" to series.featured,
                    "trending" to series.trending,
                    "premiumOnly" to series.premiumOnly,
                    "rating" to series.rating.coerceIn(0.0, 10.0),
                    "status" to series.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf<String, Any?>(
                    "title" to series.title.trim(),
                    "description" to series.description.trim(),
                    "posterUrl" to series.posterUrl.trim(),
                    "backdropUrl" to series.backdropUrl.trim(),
                    "trailerUrl" to series.trailerUrl?.trim()?.takeIf { it.isNotEmpty() },
                    "genre" to series.genre.trim().ifEmpty { "Drama" },
                    "language" to series.language.trim().ifEmpty { "Hindi" },
                    "releaseYear" to series.releaseYear.coerceIn(1900L, 2100L),
                    "ageRating" to (series.ageRating?.trim()?.ifEmpty { "UA 16+" } ?: "UA 16+"),
                    "director" to series.director?.trim()?.takeIf { it.isNotEmpty() },
                    "cast" to series.cast.take(20),
                    "totalSeasons" to series.totalSeasons.coerceIn(1L, 50L),
                    "featured" to series.featured,
                    "trending" to series.trending,
                    "premiumOnly" to series.premiumOnly,
                    "rating" to series.rating.coerceIn(0.0, 10.0),
                    "status" to series.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSeries(seriesId: String): Result<Unit> {
        val docRef = db.collection("series").document(seriesId)
        return try {
            requireSignedInUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(episode: Episode): Result<Unit> {
        val isNew = episode.id.isBlank()
        val docRef = if (isNew) db.collection("episodes").document() else db.collection("episodes").document(episode.id)
        return try {
            requireSignedInUid()
            require(episode.seriesId.isNotBlank()) { "Series must be selected." }
            require(episode.title.trim().isNotEmpty()) { "Episode title required." }
            require(episode.streamUrl.trim().isNotEmpty()) { "Episode stream URL required." }

            if (isNew) {
                val payload = mapOf<String, Any?>(
                    "seriesId" to episode.seriesId.trim(),
                    "seasonNumber" to episode.seasonNumber.coerceIn(1L, 50L),
                    "episodeNumber" to episode.episodeNumber.coerceIn(1L, 500L),
                    "title" to episode.title.trim(),
                    "description" to episode.description.trim().ifEmpty { "Episode ${episode.episodeNumber}" },
                    "thumbnailUrl" to episode.thumbnailUrl.trim(),
                    "streamUrl" to episode.streamUrl.trim(),
                    "streamAssetId" to episode.streamAssetId?.trim()?.takeIf { it.isNotEmpty() },
                    "durationMinutes" to episode.durationMinutes.coerceIn(1L, 300L),
                    "releaseDate" to episode.releaseDate?.trim()?.takeIf { it.isNotEmpty() },
                    "status" to episode.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf<String, Any?>(
                    "seasonNumber" to episode.seasonNumber.coerceIn(1L, 50L),
                    "episodeNumber" to episode.episodeNumber.coerceIn(1L, 500L),
                    "title" to episode.title.trim(),
                    "description" to episode.description.trim().ifEmpty { "Episode ${episode.episodeNumber}" },
                    "thumbnailUrl" to episode.thumbnailUrl.trim(),
                    "streamUrl" to episode.streamUrl.trim(),
                    "streamAssetId" to episode.streamAssetId?.trim()?.takeIf { it.isNotEmpty() },
                    "durationMinutes" to episode.durationMinutes.coerceIn(1L, 300L),
                    "releaseDate" to episode.releaseDate?.trim()?.takeIf { it.isNotEmpty() },
                    "status" to episode.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(episodeId: String): Result<Unit> {
        val docRef = db.collection("episodes").document(episodeId)
        return try {
            requireSignedInUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: Category): Result<Unit> {
        val isNew = category.id.isBlank()
        val docRef = if (isNew) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            requireSignedInUid()
            require(category.name.trim().isNotEmpty()) { "Category name required." }
            val slug = category.slug.trim().ifEmpty {
                category.name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-")
            }
            if (isNew) {
                docRef.set(
                    mapOf<String, Any?>(
                        "name" to category.name.trim(),
                        "nameHi" to category.nameHi?.trim()?.takeIf { it.isNotEmpty() },
                        "slug" to slug,
                        "displayOrder" to category.displayOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            } else {
                docRef.update(
                    mapOf<String, Any?>(
                        "name" to category.name.trim(),
                        "nameHi" to category.nameHi?.trim()?.takeIf { it.isNotEmpty() },
                        "slug" to slug,
                        "displayOrder" to category.displayOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveBanner(banner: Banner): Result<Unit> {
        val isNew = banner.id.isBlank()
        val docRef = if (isNew) db.collection("banners").document() else db.collection("banners").document(banner.id)
        return try {
            requireSignedInUid()
            require(banner.title.trim().isNotEmpty()) { "Banner title required." }
            require(banner.targetContentId.trim().isNotEmpty()) { "Target content ID required." }
            if (isNew) {
                docRef.set(
                    mapOf(
                        "title" to banner.title.trim(),
                        "subtitle" to banner.subtitle.trim(),
                        "imageUrl" to banner.imageUrl.trim(),
                        "targetContentId" to banner.targetContentId.trim(),
                        "targetContentType" to banner.targetContentType,
                        "displayOrder" to banner.displayOrder.coerceIn(0L, 100L),
                        "active" to banner.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to banner.title.trim(),
                        "subtitle" to banner.subtitle.trim(),
                        "imageUrl" to banner.imageUrl.trim(),
                        "targetContentId" to banner.targetContentId.trim(),
                        "targetContentType" to banner.targetContentType,
                        "displayOrder" to banner.displayOrder.coerceIn(0L, 100L),
                        "active" to banner.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAdvertisement(ad: AdvertisementConfig): Result<Unit> {
        val isNew = ad.id.isBlank()
        val docRef = if (isNew) db.collection("advertisements").document() else db.collection("advertisements").document(ad.id)
        return try {
            requireSignedInUid()
            if (isNew) {
                docRef.set(
                    mapOf(
                        "title" to ad.title.trim(),
                        "placement" to ad.placement,
                        "adUnitId" to ad.adUnitId.trim(),
                        "enabled" to ad.enabled,
                        "frequencyMinutes" to ad.frequencyMinutes.coerceIn(0L, 1440L),
                        "adFreeForPremium" to ad.adFreeForPremium,
                        "impressions" to ad.impressions.coerceAtLeast(0L),
                        "clicks" to ad.clicks.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to ad.title.trim(),
                        "placement" to ad.placement,
                        "adUnitId" to ad.adUnitId.trim(),
                        "enabled" to ad.enabled,
                        "frequencyMinutes" to ad.frequencyMinutes.coerceIn(0L, 1440L),
                        "adFreeForPremium" to ad.adFreeForPremium,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val docRef = db.collection("appSettings").document("global")
        return try {
            requireSignedInUid()
            docRef.set(
                mapOf(
                    "appName" to settings.appName.trim().ifEmpty { "NatakBox OTT" },
                    "tagline" to settings.tagline.trim().ifEmpty { "YOUR WORLD OF ENTERTAINMENT" },
                    "defaultLanguage" to settings.defaultLanguage,
                    "adsEnabled" to settings.adsEnabled,
                    "adFrequencyMinutes" to settings.adFrequencyMinutes.coerceIn(0L, 1440L),
                    "maintenanceMode" to settings.maintenanceMode,
                    "supportEmail" to settings.supportEmail.trim().ifEmpty { "support@natakbox.com" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishNotification(item: NotificationItem): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            requireSignedInUid()
            require(item.title.trim().isNotEmpty()) { "Notification title required." }
            require(item.body.trim().isNotEmpty()) { "Notification message required." }
            docRef.set(
                mapOf<String, Any?>(
                    "title" to item.title.trim(),
                    "titleHi" to item.titleHi?.trim()?.takeIf { it.isNotEmpty() },
                    "body" to item.body.trim(),
                    "bodyHi" to item.bodyHi?.trim()?.takeIf { it.isNotEmpty() },
                    "targetAudience" to item.targetAudience,
                    "active" to item.active,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun initializeStarterCatalog(): Result<Unit> {
        return try {
            requireSignedInUid()
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()

            val settingsRef = db.collection("appSettings").document("global")
            batch.set(
                settingsRef,
                mapOf(
                    "appName" to "NatakBox OTT",
                    "tagline" to "YOUR WORLD OF ENTERTAINMENT",
                    "defaultLanguage" to "en",
                    "adsEnabled" to true,
                    "adFrequencyMinutes" to 15L,
                    "maintenanceMode" to false,
                    "supportEmail" to "support@natakbox.com",
                    "updatedAt" to ts
                )
            )

            val categories = listOf(
                Triple("cat_thriller", "Thriller", "थ्रिलर"),
                Triple("cat_drama", "Drama", "ड्रामा"),
                Triple("cat_scifi", "Sci-Fi", "साइंस फिक्शन"),
                Triple("cat_action", "Action", "एक्शन")
            )
            categories.forEachIndexed { idx, (id, en, hi) ->
                batch.set(
                    db.collection("categories").document(id),
                    mapOf(
                        "name" to en,
                        "nameHi" to hi,
                        "slug" to en.lowercase().replace(" ", "-"),
                        "displayOrder" to idx.toLong(),
                        "active" to true,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
            }

            val movie1Ref = db.collection("movies").document("movie_monsoon_noir")
            batch.set(
                movie1Ref,
                mapOf(
                    "title" to "Monsoon Noir",
                    "originalTitle" to "Barsaat Ki Raat",
                    "description" to "During a relentless Mumbai monsoon, a suspended detective uncovers an encrypted syndicate running beneath the coastal skyline.",
                    "posterUrl" to "drawable://thriller",
                    "backdropUrl" to "drawable://hero",
                    "trailerUrl" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    "streamUrl" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    "streamAssetId" to "mux-x36xhzz",
                    "releaseYear" to 2026L,
                    "language" to "Hindi",
                    "genre" to "Thriller",
                    "durationMinutes" to 134L,
                    "ageRating" to "UA 16+",
                    "director" to "Vikramaditya Rao",
                    "cast" to listOf("Kabir Sen", "Meera Deshmukh", "Raghav Verma"),
                    "featured" to true,
                    "trending" to true,
                    "premiumOnly" to false,
                    "rating" to 8.9,
                    "viewCount" to 1420L,
                    "status" to ContentStatus.PUBLISHED.name,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            val movie2Ref = db.collection("movies").document("movie_orbit_zero")
            batch.set(
                movie2Ref,
                mapOf(
                    "title" to "Orbit Zero",
                    "originalTitle" to "Antariksh Shunya",
                    "description" to "When deep-space telemetry goes dark above Saturn's outer ring, an orbital navigator races against solar collapse to bring the crew home.",
                    "posterUrl" to "drawable://scifi",
                    "backdropUrl" to "drawable://scifi",
                    "streamUrl" to "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                    "streamAssetId" to "hls-orbit-zero",
                    "releaseYear" to 2026L,
                    "language" to "English",
                    "genre" to "Sci-Fi",
                    "durationMinutes" to 148L,
                    "ageRating" to "UA 13+",
                    "director" to "Ananya Iyer",
                    "cast" to listOf("Devansh Kulkarni", "Tara Nair"),
                    "featured" to true,
                    "trending" to true,
                    "premiumOnly" to true,
                    "rating" to 9.2,
                    "viewCount" to 980L,
                    "status" to ContentStatus.PUBLISHED.name,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            val series1Ref = db.collection("series").document("series_darbar_chronicles")
            batch.set(
                series1Ref,
                mapOf(
                    "title" to "Darbar Chronicles",
                    "description" to "Behind sandstone arches and silk curtains, three heirs compete for an empire in a sweeping tale of loyalty, betrayal, and legacy.",
                    "posterUrl" to "drawable://drama",
                    "backdropUrl" to "drawable://drama",
                    "genre" to "Drama",
                    "language" to "Hindi",
                    "releaseYear" to 2026L,
                    "ageRating" to "UA 13+",
                    "director" to "Sanjay Bhansali",
                    "cast" to listOf("Rajveer Singh", "Kavya Rathore", "Mahesh Joshi"),
                    "totalSeasons" to 1L,
                    "featured" to true,
                    "trending" to true,
                    "premiumOnly" to false,
                    "rating" to 9.0,
                    "status" to ContentStatus.PUBLISHED.name,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("episodes").document("ep_darbar_s1_e1"),
                mapOf(
                    "seriesId" to "series_darbar_chronicles",
                    "seasonNumber" to 1L,
                    "episodeNumber" to 1L,
                    "title" to "Lanterns of Amber",
                    "description" to "The royal proclamation sets off an unexpected alliance inside the western courtyard.",
                    "thumbnailUrl" to "drawable://drama",
                    "streamUrl" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    "streamAssetId" to "hls-darbar-s1e1",
                    "durationMinutes" to 48L,
                    "releaseDate" to "2026-11-10",
                    "status" to ContentStatus.PUBLISHED.name,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("episodes").document("ep_darbar_s1_e2"),
                mapOf(
                    "seriesId" to "series_darbar_chronicles",
                    "seasonNumber" to 1L,
                    "episodeNumber" to 2L,
                    "title" to "The Sealed Decree",
                    "description" to "A hidden ledger surfaces on the eve of the coronation festival.",
                    "thumbnailUrl" to "drawable://hero",
                    "streamUrl" to "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                    "streamAssetId" to "hls-darbar-s1e2",
                    "durationMinutes" to 52L,
                    "releaseDate" to "2026-11-17",
                    "status" to ContentStatus.PUBLISHED.name,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("banners").document("banner_featured_1"),
                mapOf(
                    "title" to "Monsoon Noir",
                    "subtitle" to "Original Crime Thriller • Hindi • 4K HLS",
                    "imageUrl" to "drawable://hero",
                    "targetContentId" to "movie_monsoon_noir",
                    "targetContentType" to ContentType.MOVIE.name,
                    "displayOrder" to 0L,
                    "active" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("banners").document("banner_featured_2"),
                mapOf(
                    "title" to "Darbar Chronicles",
                    "subtitle" to "New Web Series • Season 1 Streaming Now",
                    "imageUrl" to "drawable://drama",
                    "targetContentId" to "series_darbar_chronicles",
                    "targetContentType" to ContentType.SERIES.name,
                    "displayOrder" to 1L,
                    "active" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("advertisements").document("ad_home_banner"),
                mapOf(
                    "title" to "NatakBox AdMob Home Banner",
                    "placement" to "HOME_BANNER",
                    "adUnitId" to "ca-app-pub-3940256099942544/6300978111",
                    "enabled" to true,
                    "frequencyMinutes" to 15L,
                    "adFreeForPremium" to true,
                    "impressions" to 0L,
                    "clicks" to 0L,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("notifications").document("notif_welcome"),
                mapOf(
                    "title" to "Welcome to NatakBox OTT",
                    "titleHi" to "नाटकबॉक्स ओटीटी में आपका स्वागत है",
                    "body" to "Stream Monochrome Originals, Hindi blockbusters, and adaptive HLS series.",
                    "bodyHi" to "ओरिजिनल वेब सीरीज़ और ब्लॉकबस्टर फ़िल्में अभी स्ट्रीम करें।",
                    "targetAudience" to "ALL",
                    "active" to true,
                    "createdAt" to ts
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog/starter")
            Result.failure(e)
        }
    }
}
