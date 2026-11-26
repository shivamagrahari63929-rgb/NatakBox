package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminRecord
import com.example.data.model.ContentType
import com.example.data.model.PaymentRecord
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistEntry
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class UserSessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "shivamagrahari63929@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedSuperAdmin(user: FirebaseUser? = auth.currentUser): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email?.equals(BOOTSTRAPPED_SUPER_ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun ensureUserProfileExists(user: FirebaseUser): Result<Unit> {
        val docRef = db.collection("users").document(user.uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf<String, Any?>(
                    "userId" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "NatakBox Viewer").take(80),
                    "email" to (user.email ?: "viewer@natakbox.com").take(160),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "role" to UserRole.USER.name,
                    "preferredLanguage" to "en",
                    "subscriptionStatus" to SubscriptionTier.FREE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        return db.collection("users").document(userId).snapshots().map { snapshot ->
            if (snapshot.exists()) {
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        }
    }

    fun observeAdminRole(userId: String): Flow<UserRole> {
        val bootstrapped = isBootstrappedSuperAdmin(auth.currentUser)
        return db.collection("admins").document(userId).snapshots().map { snapshot ->
            if (bootstrapped) {
                UserRole.SUPER_ADMIN
            } else if (snapshot.exists()) {
                val record = snapshot.toObject(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                UserRole.fromRaw(record?.role)
            } else {
                UserRole.USER
            }
        }
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("watchHistory")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
        )
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<SubscriptionRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        )
    }

    fun observePayments(userId: String): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> {
        return db.collection("users").snapshots().map { snapshot ->
            snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllAdmins(): Flow<List<AdminRecord>> {
        return db.collection("admins").snapshots().map { snapshot ->
            snapshot.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    suspend fun updateProfilePreferences(displayName: String, preferredLanguage: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            require(displayName.trim().isNotEmpty() && displayName.length <= 80) { "Display name must be 1-80 characters." }
            require(preferredLanguage in listOf("en", "hi")) { "Unsupported language" }
            docRef.update(
                mapOf(
                    "displayName" to displayName.trim(),
                    "preferredLanguage" to preferredLanguage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertWatchHistory(
        contentId: String,
        contentType: ContentType,
        title: String,
        posterUrl: String?,
        episodeId: String?,
        seasonNumber: Long?,
        episodeNumber: Long?,
        progressSeconds: Long,
        durationSeconds: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("watchHistory").document(contentId)
        return try {
            val safeProgress = progressSeconds.coerceIn(0L, 86400L)
            val safeDuration = durationSeconds.coerceIn(0L, 86400L)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mapOf<String, Any?>(
                    "title" to title.take(160),
                    "posterUrl" to posterUrl?.take(500),
                    "episodeId" to episodeId?.take(128),
                    "seasonNumber" to seasonNumber?.coerceIn(0L, 100L),
                    "episodeNumber" to episodeNumber?.coerceIn(0L, 500L),
                    "progressSeconds" to safeProgress,
                    "durationSeconds" to safeDuration,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "contentId" to contentId,
                    "contentType" to contentType.name,
                    "title" to title.take(160),
                    "posterUrl" to posterUrl?.take(500),
                    "episodeId" to episodeId?.take(128),
                    "seasonNumber" to seasonNumber?.coerceIn(0L, 100L),
                    "episodeNumber" to episodeNumber?.coerceIn(0L, 500L),
                    "progressSeconds" to safeProgress,
                    "durationSeconds" to safeDuration,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeWatchHistory(contentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("watchHistory").document(contentId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleWatchlist(
        contentId: String,
        contentType: ContentType,
        title: String,
        posterUrl: String?,
        genre: String?,
        releaseYear: Long?,
        premiumOnly: Boolean,
        currentlySaved: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("watchlist").document(contentId)
        return try {
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "contentId" to contentId,
                    "contentType" to contentType.name,
                    "title" to title.take(160),
                    "posterUrl" to posterUrl?.take(500),
                    "genre" to genre?.take(60),
                    "releaseYear" to releaseYear?.coerceIn(1900L, 2100L),
                    "premiumOnly" to premiumOnly,
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // Super Admin only: Grant/Revoke Admin Role
    suspend fun grantAdminRole(targetUid: String, email: String, displayName: String, role: UserRole): Result<Unit> {
        val callerUid = requireUserId()
        val adminDocRef = db.collection("admins").document(targetUid)
        return try {
            if (role == UserRole.USER) {
                adminDocRef.delete().await()
            } else {
                adminDocRef.set(
                    mapOf(
                        "userId" to targetUid.trim(),
                        "email" to email.trim(),
                        "displayName" to displayName.trim().ifEmpty { "Admin" },
                        "role" to role.name,
                        "grantedByUid" to callerUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Mirror role badge on user profile if exists
            db.collection("users").document(targetUid).update(
                mapOf("role" to role.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, adminDocRef.path)
            Result.failure(e)
        }
    }

    // Super Admin only: Grant or revoke verified subscription tier
    suspend fun adminSetUserSubscription(targetUid: String, tier: SubscriptionTier): Result<Unit> {
        val userDoc = db.collection("users").document(targetUid)
        val subDoc = userDoc.collection("subscriptions").document("current")
        return try {
            requireUserId()
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()
            batch.update(
                userDoc,
                mapOf("subscriptionStatus" to tier.name, "updatedAt" to ts)
            )
            val endMillis = if (tier == SubscriptionTier.PREMIUM_YEARLY) {
                System.currentTimeMillis() + 365L * 86_400_000L
            } else {
                System.currentTimeMillis() + 30L * 86_400_000L
            }
            batch.set(
                subDoc,
                mapOf(
                    "userId" to targetUid,
                    "planId" to tier.name,
                    "provider" to "ADMIN_GRANT",
                    "status" to if (tier == SubscriptionTier.FREE) "CANCELLED" else "ACTIVE",
                    "startDate" to ts,
                    "endDate" to Timestamp(Date(endMillis)),
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subDoc.path)
            Result.failure(e)
        }
    }
}
