package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    USER, ADMIN, SUPER_ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class SubscriptionTier(val labelEn: String, val labelHi: String) {
    FREE("Free Plan", "निःशुल्क प्लान"),
    PREMIUM_MONTHLY("Premium Monthly", "प्रीमियम मासिक"),
    PREMIUM_YEARLY("Premium Yearly", "प्रीमियम वार्षिक");

    companion object {
        fun fromRaw(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class ContentType {
    MOVIE, SERIES;

    companion object {
        fun fromRaw(raw: String?): ContentType =
            entries.firstOrNull { it.name == raw } ?: MOVIE
    }
}

enum class ContentStatus {
    PUBLISHED, DRAFT, SCHEDULED;

    companion object {
        fun fromRaw(raw: String?): ContentStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.USER.name,
    val preferredLanguage: String = "en",
    val subscriptionStatus: String = SubscriptionTier.FREE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedTier: SubscriptionTier get() = SubscriptionTier.fromRaw(subscriptionStatus)
    val isPremiumActive: Boolean get() = parsedTier != SubscriptionTier.FREE
}

@Keep
@IgnoreExtraProperties
data class Movie(
    @DocumentId val id: String = "",
    val title: String = "",
    val originalTitle: String? = null,
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String? = null,
    val streamUrl: String = "",
    val streamAssetId: String? = null,
    val releaseYear: Long = 2026L,
    val language: String = "Hindi",
    val genre: String = "Drama",
    val durationMinutes: Long = 120L,
    val ageRating: String = "UA 13+",
    val director: String? = null,
    val cast: List<String> = emptyList(),
    val featured: Boolean = false,
    val trending: Boolean = false,
    val premiumOnly: Boolean = false,
    val rating: Double = 8.0,
    val viewCount: Long = 0L,
    val status: String = ContentStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Series(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String? = null,
    val genre: String = "Thriller",
    val language: String = "Hindi",
    val releaseYear: Long = 2026L,
    val ageRating: String? = "UA 16+",
    val director: String? = null,
    val cast: List<String> = emptyList(),
    val totalSeasons: Long = 1L,
    val featured: Boolean = false,
    val trending: Boolean = false,
    val premiumOnly: Boolean = false,
    val rating: Double = 8.5,
    val status: String = ContentStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val id: String = "",
    val seriesId: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val title: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val streamUrl: String = "",
    val streamAssetId: String? = null,
    val durationMinutes: Long = 45L,
    val releaseDate: String? = null,
    val status: String = ContentStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameHi: String? = null,
    val slug: String = "",
    val displayOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    val targetContentId: String = "",
    val targetContentType: String = ContentType.MOVIE.name,
    val displayOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val posterUrl: String? = null,
    val episodeId: String? = null,
    val seasonNumber: Long? = null,
    val episodeNumber: Long? = null,
    val progressSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() = if (durationSeconds > 0L) (progressSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class WatchlistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentId: String = "",
    val contentType: String = ContentType.MOVIE.name,
    val title: String = "",
    val posterUrl: String? = null,
    val genre: String? = null,
    val releaseYear: Long? = null,
    val premiumOnly: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = SubscriptionTier.FREE.name,
    val provider: String = "GOOGLE_PLAY",
    val providerSubscriptionId: String? = null,
    val status: String = "ACTIVE",
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val amountInr: Long = 0L,
    val currency: String = "INR",
    val provider: String = "GOOGLE_PLAY",
    val transactionRef: String? = null,
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdvertisementConfig(
    @DocumentId val id: String = "",
    val title: String = "",
    val placement: String = "HOME_BANNER",
    val adUnitId: String = "",
    val enabled: Boolean = true,
    val frequencyMinutes: Long = 15L,
    val adFreeForPremium: Boolean = true,
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "global",
    val appName: String = "NatakBox OTT",
    val tagline: String = "YOUR WORLD OF ENTERTAINMENT",
    val defaultLanguage: String = "en",
    val adsEnabled: Boolean = true,
    val adFrequencyMinutes: Long = 15L,
    val maintenanceMode: Boolean = false,
    val supportEmail: String = "support@natakbox.com",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.ADMIN.name,
    val grantedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleHi: String? = null,
    val body: String = "",
    val bodyHi: String? = null,
    val targetAudience: String = "ALL",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)
