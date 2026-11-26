package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.MediaUploadFolder
import com.example.data.firebase.MediaUploadRepository
import com.example.data.firebase.UploadProgressState
import com.example.data.firebase.UploadedMediaResult
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.AdminRecord
import com.example.data.model.AdvertisementConfig
import com.example.data.model.AppSettings
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.ContentStatus
import com.example.data.model.ContentType
import com.example.data.model.Episode
import com.example.data.model.Movie
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentRecord
import com.example.data.model.Series
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionTier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.example.data.preferences.OttStrings
import com.example.data.preferences.stringsForLanguage
import com.example.data.repository.OttCatalogRepository
import com.example.data.repository.UserSessionRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainOttViewModel(
    private val catalogRepo: OttCatalogRepository,
    private val sessionRepo: UserSessionRepository,
    private val currentUserId: String,
    private val mediaUploadRepo: MediaUploadRepository = MediaUploadRepository()
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLanguageFilter = MutableStateFlow("ALL")
    val selectedLanguageFilter: StateFlow<String> = _selectedLanguageFilter.asStateFlow()

    private val _selectedGenreFilter = MutableStateFlow("ALL")
    val selectedGenreFilter: StateFlow<String> = _selectedGenreFilter.asStateFlow()

    private val _selectedAccessFilter = MutableStateFlow("ALL")
    val selectedAccessFilter: StateFlow<String> = _selectedAccessFilter.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _uploadProgress = MutableStateFlow(UploadProgressState())
    val uploadProgress: StateFlow<UploadProgressState> = _uploadProgress.asStateFlow()

    private var activeUploadJob: Job? = null

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                sessionRepo.ensureUserProfileExists(user)
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> {
        return map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val msg = unwrapFirestoreMessage(error, fallbackError)
                Log.w(tag, "Stream error: $msg", firestoreError ?: error)
                emit(UiState.Error(msg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    val userRole: StateFlow<UserRole> = sessionRepo.observeAdminRole(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(
                if (sessionRepo.isBootstrappedSuperAdmin()) UserRole.SUPER_ADMIN else UserRole.USER
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (sessionRepo.isBootstrappedSuperAdmin()) UserRole.SUPER_ADMIN else UserRole.USER
        )

    val userProfile: StateFlow<UserProfile?> = sessionRepo.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    val strings: StateFlow<OttStrings> = userProfile
        .map { stringsForLanguage(it?.preferredLanguage ?: "en") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = stringsForLanguage("en")
        )

    val moviesState: StateFlow<UiState<List<Movie>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeMovies(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("MoviesVM", "Failed to load movies")

    val seriesState: StateFlow<UiState<List<Series>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeSeries(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("SeriesVM", "Failed to load series")

    val categoriesState: StateFlow<UiState<List<Category>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeCategories(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("CategoriesVM", "Failed to load categories")

    val bannersState: StateFlow<UiState<List<Banner>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeBanners(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("BannersVM", "Failed to load featured banners")

    val advertisementsState: StateFlow<UiState<List<AdvertisementConfig>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeAdvertisements(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("AdsVM", "Failed to load ad configurations")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> = userRole
        .flatMapLatest { role ->
            catalogRepo.observeNotifications(includeAllForAdmin = role != UserRole.USER)
        }
        .toUiState("NotifVM", "Failed to load notifications")

    val appSettings: StateFlow<AppSettings> = catalogRepo.observeAppSettings()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(AppSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppSettings()
        )

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryEntry>>> =
        sessionRepo.observeWatchHistory(currentUserId)
            .toUiState("HistoryVM", "Failed to load watch history")

    val watchlistState: StateFlow<UiState<List<WatchlistEntry>>> =
        sessionRepo.observeWatchlist(currentUserId)
            .toUiState("WatchlistVM", "Failed to load watchlist")

    val subscriptionsState: StateFlow<UiState<List<SubscriptionRecord>>> =
        sessionRepo.observeSubscriptions(currentUserId)
            .toUiState("SubVM", "Failed to load subscriptions")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        sessionRepo.observePayments(currentUserId)
            .toUiState("PaymentsVM", "Failed to load payments")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = userRole
        .flatMapLatest { role ->
            if (role != UserRole.USER) sessionRepo.observeAllUsersForAdmin() else flowOf(emptyList())
        }
        .toUiState("AdminUsersVM", "Failed to load users")

    val adminListState: StateFlow<UiState<List<AdminRecord>>> = userRole
        .flatMapLatest { role ->
            if (role != UserRole.USER) sessionRepo.observeAllAdmins() else flowOf(emptyList())
        }
        .toUiState("AdminListVM", "Failed to load admins")

    val adminEpisodesState: StateFlow<UiState<List<Episode>>> = userRole
        .flatMapLatest { role ->
            if (role != UserRole.USER) catalogRepo.observeAllEpisodesForAdmin() else flowOf(emptyList())
        }
        .toUiState("AdminEpVM", "Failed to load episodes")

    fun observeSeriesEpisodes(seriesId: String): Flow<UiState<List<Episode>>> {
        return userRole.flatMapLatest { role ->
            catalogRepo.observeEpisodesForSeries(seriesId, includeAllForAdmin = role != UserRole.USER)
        }.map<List<Episode>, UiState<List<Episode>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(unwrapFirestoreMessage(error, "Failed to load episodes")))
            }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateLanguageFilter(lang: String) {
        _selectedLanguageFilter.value = lang
    }

    fun updateGenreFilter(genre: String) {
        _selectedGenreFilter.value = genre
    }

    fun updateAccessFilter(access: String) {
        _selectedAccessFilter.value = access
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedLanguageFilter.value = "ALL"
        _selectedGenreFilter.value = "ALL"
        _selectedAccessFilter.value = "ALL"
    }

    fun setLanguage(langCode: String) {
        val currentName = userProfile.value?.displayName
            ?: Firebase.auth.currentUser?.displayName
            ?: "NatakBox Viewer"
        viewModelScope.launch {
            sessionRepo.updateProfilePreferences(currentName, langCode)
                .onSuccess {
                    _toastEvents.tryEmit(if (langCode == "hi") "भाषा हिंदी में बदल गई" else "Language updated to English")
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update language") }
        }
    }

    fun updateDisplayName(newName: String) {
        val lang = userProfile.value?.preferredLanguage ?: "en"
        viewModelScope.launch {
            sessionRepo.updateProfilePreferences(newName, lang)
                .onSuccess { _toastEvents.tryEmit("Profile updated") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun toggleWatchlist(
        contentId: String,
        contentType: ContentType,
        title: String,
        posterUrl: String?,
        genre: String?,
        releaseYear: Long?,
        premiumOnly: Boolean,
        currentlySaved: Boolean
    ) {
        viewModelScope.launch {
            sessionRepo.toggleWatchlist(
                contentId = contentId,
                contentType = contentType,
                title = title,
                posterUrl = posterUrl,
                genre = genre,
                releaseYear = releaseYear,
                premiumOnly = premiumOnly,
                currentlySaved = currentlySaved
            ).onSuccess {
                _toastEvents.tryEmit(if (currentlySaved) "Removed from My List" else "Added to My List")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Could not update My List")
            }
        }
    }

    fun syncPlaybackProgress(
        contentId: String,
        contentType: ContentType,
        title: String,
        posterUrl: String?,
        episodeId: String?,
        seasonNumber: Long?,
        episodeNumber: Long?,
        progressSeconds: Long,
        durationSeconds: Long
    ) {
        viewModelScope.launch {
            sessionRepo.upsertWatchHistory(
                contentId = contentId,
                contentType = contentType,
                title = title,
                posterUrl = posterUrl,
                episodeId = episodeId,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                progressSeconds = progressSeconds,
                durationSeconds = durationSeconds
            )
        }
    }

    fun removeHistoryItem(contentId: String) {
        viewModelScope.launch {
            sessionRepo.removeWatchHistory(contentId)
                .onSuccess { _toastEvents.tryEmit("Removed from Watch History") }
        }
    }

    fun saveMovie(movie: Movie) = runAdminAction("Movie saved") { catalogRepo.saveMovie(movie) }
    fun toggleMovieStatus(movieId: String, status: ContentStatus) =
        runAdminAction("Movie status updated to ${status.name}") { catalogRepo.toggleMovieStatus(movieId, status) }
    fun deleteMovie(movieId: String) = runAdminAction("Movie deleted") { catalogRepo.deleteMovie(movieId) }

    fun saveSeries(series: Series) = runAdminAction("Series saved") { catalogRepo.saveSeries(series) }
    fun deleteSeries(seriesId: String) = runAdminAction("Series deleted") { catalogRepo.deleteSeries(seriesId) }

    fun saveEpisode(episode: Episode) = runAdminAction("Episode saved") { catalogRepo.saveEpisode(episode) }
    fun deleteEpisode(episodeId: String) = runAdminAction("Episode deleted") { catalogRepo.deleteEpisode(episodeId) }

    fun saveCategory(category: Category) = runAdminAction("Category saved") { catalogRepo.saveCategory(category) }
    fun saveBanner(banner: Banner) = runAdminAction("Banner saved") { catalogRepo.saveBanner(banner) }
    fun saveAdvertisement(ad: AdvertisementConfig) = runAdminAction("Ad configuration saved") { catalogRepo.saveAdvertisement(ad) }
    fun saveAppSettings(settings: AppSettings) = runAdminAction("App settings saved") { catalogRepo.saveAppSettings(settings) }
    fun publishNotification(item: NotificationItem) = runAdminAction("Notification published") { catalogRepo.publishNotification(item) }
    fun initializeStarterCatalog() = runAdminAction("Starter catalog published to Firestore") { catalogRepo.initializeStarterCatalog() }

    fun grantAdminRole(uid: String, email: String, name: String, role: UserRole) =
        runAdminAction("Role updated to ${role.name}") { sessionRepo.grantAdminRole(uid, email, name, role) }

    fun adminSetSubscription(uid: String, tier: SubscriptionTier) =
        runAdminAction("Subscription set to ${tier.name}") { sessionRepo.adminSetUserSubscription(uid, tier) }

    fun startGalleryUpload(
        context: Context,
        uri: Uri,
        folder: MediaUploadFolder,
        onComplete: (UploadedMediaResult) -> Unit
    ) {
        activeUploadJob?.cancel()
        val appContext = context.applicationContext
        activeUploadJob = viewModelScope.launch {
            val result = mediaUploadRepo.uploadGalleryMedia(
                context = appContext,
                uri = uri,
                folder = folder,
                onProgress = { state -> _uploadProgress.value = state }
            )
            result.onSuccess { uploaded ->
                _toastEvents.tryEmit("Uploaded: ${uploaded.displayName}")
                onComplete(uploaded)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    _toastEvents.tryEmit(err.localizedMessage ?: "Upload failed")
                }
            }
        }
    }

    fun cancelGalleryUpload() {
        activeUploadJob?.cancel()
        activeUploadJob = null
        _uploadProgress.value = UploadProgressState(active = false)
    }

    fun clearUploadState() {
        if (!_uploadProgress.value.active) {
            _uploadProgress.value = UploadProgressState()
        }
    }

    fun notifyMessage(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun runAdminAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result
                .onSuccess { _toastEvents.tryEmit(successMsg) }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }
}
