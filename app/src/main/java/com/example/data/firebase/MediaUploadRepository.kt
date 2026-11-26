package com.example.data.firebase

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume

private const val UPLOAD_TAG = "MediaUpload"
private const val MAX_VIDEO_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB
private const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L // 25 MB

enum class MediaUploadFolder(val pathPrefix: String) {
    MOVIES("movies"),
    EPISODES("episodes"),
    POSTERS("posters"),
    BACKDROPS("backdrops")
}

data class UploadProgressState(
    val active: Boolean = false,
    val target: MediaUploadFolder? = null,
    val fileName: String = "",
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val fraction: Float = 0f,
    val errorMessage: String? = null
)

data class UploadedMediaResult(
    val downloadUrl: String,
    val storagePath: String,
    val displayName: String,
    val sizeBytes: Long,
    val detectedDurationMinutes: Long? = null
)

data class PickedFileInfo(
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val durationMinutes: Long? = null
)

class MediaUploadRepository(
    private val storage: FirebaseStorage = Firebase.storage,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun inspectPickedMedia(context: Context, uri: Uri, isVideo: Boolean): PickedFileInfo {
        val resolver = context.contentResolver
        var displayName = if (isVideo) "movie_upload.mp4" else "poster_upload.jpg"
        var sizeBytes = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val mimeType = resolver.getType(uri)?.takeIf { it.isNotBlank() }
            ?: if (isVideo) "video/mp4" else "image/jpeg"

        var durationMinutes: Long? = null
        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (durationMs != null && durationMs > 0L) {
                    durationMinutes = ((durationMs + 59_999L) / 60_000L).coerceIn(1L, 600L)
                }
            } catch (e: Exception) {
                Log.w(UPLOAD_TAG, "Unable to read video duration metadata: ${e.message}")
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

        return PickedFileInfo(
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            durationMinutes = durationMinutes
        )
    }

    suspend fun uploadGalleryMedia(
        context: Context,
        uri: Uri,
        folder: MediaUploadFolder,
        onProgress: (UploadProgressState) -> Unit
    ): Result<UploadedMediaResult> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Admin sign-in required before uploading media."))
        }

        val isVideo = folder == MediaUploadFolder.MOVIES || folder == MediaUploadFolder.EPISODES
        val info = inspectPickedMedia(context, uri, isVideo = isVideo)

        if (isVideo && info.mimeType.startsWith("image/")) {
            return Result.failure(IllegalArgumentException("Please select a video file, not an image."))
        }
        if (!isVideo && info.mimeType.startsWith("video/")) {
            return Result.failure(IllegalArgumentException("Please select an image file for poster/backdrop."))
        }
        if (info.sizeBytes == 0L) {
            return Result.failure(IllegalArgumentException("Selected file appears to be empty."))
        }
        val maxAllowed = if (isVideo) MAX_VIDEO_BYTES else MAX_IMAGE_BYTES
        if (info.sizeBytes > maxAllowed) {
            val limitLabel = if (isVideo) "2 GB" else "25 MB"
            return Result.failure(IllegalArgumentException("Selected file exceeds the $limitLabel upload limit."))
        }

        val safeName = sanitizeFileName(info.displayName, fallbackExt = if (isVideo) "mp4" else "jpg")
        val storagePath = "${folder.pathPrefix}/$uid/${System.currentTimeMillis()}_$safeName".take(160)
        val ref = storage.reference.child(storagePath)
        val metadata = storageMetadata {
            contentType = info.mimeType
        }

        onProgress(
            UploadProgressState(
                active = true,
                target = folder,
                fileName = info.displayName,
                bytesTransferred = 0L,
                totalBytes = info.sizeBytes.coerceAtLeast(0L),
                fraction = 0f
            )
        )

        return try {
            val uploadOutcome = suspendCancellableCoroutine<Result<Unit>> { continuation ->
                val task = ref.putFile(uri, metadata)

                task.addOnProgressListener { snapshot ->
                    val total = snapshot.totalByteCount.coerceAtLeast(info.sizeBytes).coerceAtLeast(1L)
                    val transferred = snapshot.bytesTransferred.coerceAtLeast(0L)
                    val fraction = (transferred.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    onProgress(
                        UploadProgressState(
                            active = true,
                            target = folder,
                            fileName = info.displayName,
                            bytesTransferred = transferred,
                            totalBytes = total,
                            fraction = fraction
                        )
                    )
                }

                task.addOnSuccessListener {
                    if (continuation.isActive) {
                        continuation.resume(Result.success(Unit))
                    }
                }

                task.addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(error))
                    }
                }

                continuation.invokeOnCancellation {
                    task.cancel()
                }
            }

            uploadOutcome.getOrThrow()
            val downloadUrl = ref.downloadUrl.await().toString()
            if (downloadUrl.length > 1000) {
                return Result.failure(IllegalStateException("Uploaded URL exceeds 1000-character limit."))
            }

            onProgress(UploadProgressState(active = false))
            Result.success(
                UploadedMediaResult(
                    downloadUrl = downloadUrl,
                    storagePath = storagePath,
                    displayName = info.displayName,
                    sizeBytes = info.sizeBytes.coerceAtLeast(0L),
                    detectedDurationMinutes = info.durationMinutes
                )
            )
        } catch (e: CancellationException) {
            onProgress(UploadProgressState(active = false))
            throw e
        } catch (e: Exception) {
            val readableError = formatStorageError(e)
            Log.e(UPLOAD_TAG, "Upload failed for $storagePath: $readableError", e)
            onProgress(UploadProgressState(active = false, errorMessage = readableError))
            Result.failure(IllegalStateException(readableError, e))
        }
    }

    private fun sanitizeFileName(raw: String, fallbackExt: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.')
            .take(64)
        return if (base.isBlank()) "upload.$fallbackExt" else base
    }

    private fun formatStorageError(error: Exception): String {
        if (error is StorageException) {
            return when (error.errorCode) {
                StorageException.ERROR_NOT_AUTHORIZED,
                StorageException.ERROR_NOT_AUTHENTICATED ->
                    "Firebase Storage denied access. Enable Storage and allow authenticated admin writes in Firebase Console Storage Rules for natakbox-efe44."
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND,
                StorageException.ERROR_OBJECT_NOT_FOUND ->
                    "Firebase Storage bucket is not initialized yet. Open Firebase Console -> Storage and click Get Started for natakbox-efe44."
                StorageException.ERROR_CANCELED ->
                    "Upload cancelled."
                else -> error.localizedMessage ?: "Firebase Storage upload failed (code ${error.errorCode})."
            }
        }
        return error.localizedMessage ?: "Media upload failed. Please try again."
    }
}
