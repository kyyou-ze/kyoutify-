package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val bio: String = "",
    val dailyGoalMinutes: Long = 50L,
    val archetype: String = "",
    val totalMinutes: Long = 0L,
    val totalPlays: Long = 0L,
    val topArtist: String = "",
    val signatureTitle: String = "",
    val signatureArtist: String = "",
    val accentTheme: String = "SAGE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudProfileSyncPayload(
    val alias: String,
    val bio: String,
    val dailyGoalMinutes: Int,
    val archetype: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val topArtist: String,
    val signatureTitle: String,
    val signatureArtist: String,
    val accentTheme: String
)

@Keep
@IgnoreExtraProperties
data class CloudSonicBlend(
    @DocumentId val id: String = "",
    val blendCode: String = "",
    val ownerUid: String = "",
    val alias: String = "",
    val archetypeTitle: String = "",
    val badgeCode: String = "",
    val payloadCode: String = "",
    val topArtist: String = "",
    val accentTheme: String = "SAGE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSonicBlendPayload(
    val blendCode: String,
    val alias: String,
    val archetypeTitle: String,
    val badgeCode: String,
    val payloadCode: String,
    val topArtist: String,
    val accentTheme: String
)

/**
 * Repository Firestore untuk sinkronisasi profil pendengar Kyoutify (/users/{userId}).
 * Seluruh operasi selalu terhubung ke named database ID dari `R.string.firestore_database_id`
 * dan hanya dijalankan ketika pengguna telah terautentikasi via Google Sign-In.
 */
class FirestoreProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeProfile(userId: String): Flow<CloudUserProfile?> {
        require(userId.isNotBlank()) { "User ID tidak boleh kosong" }
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
    }

    suspend fun syncProfile(
        userId: String,
        payload: CloudProfileSyncPayload
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = auth.currentUser?.uid
                ?: error("Silakan masuk dengan Google sebelum menyinkronkan profil.")
            check(uid == userId) { "Sesi pengguna berubah; sinkronisasi dibatalkan." }

            val safeAlias = payload.alias.trim().ifBlank { "Pendengar Kyoutify" }.take(40)
            val safeBio = payload.bio.trim().take(180)
            val safeGoal = payload.dailyGoalMinutes.coerceIn(10, 600).toLong()
            val safeArchetype = payload.archetype.trim().take(60)
            val safeMinutes = payload.totalMinutes.coerceIn(0L, 10_000_000L)
            val safePlays = payload.totalPlays.coerceIn(0, 10_000_000).toLong()
            val safeTopArtist = payload.topArtist.trim().take(100)
            val safeSigTitle = payload.signatureTitle.trim().take(120)
            val safeSigArtist = payload.signatureArtist.trim().take(100)
            val safeTheme = payload.accentTheme.takeIf {
                it in setOf("SAGE", "SAND", "LAVENDER", "SLATE")
            } ?: "SAGE"

            val docRef = db.collection("users").document(userId)
            val existingSnap = docRef.get().awaitTask()

            if (!existingSnap.exists()) {
                val createData = mapOf(
                    "userId" to uid,
                    "alias" to safeAlias,
                    "bio" to safeBio,
                    "dailyGoalMinutes" to safeGoal,
                    "archetype" to safeArchetype,
                    "totalMinutes" to safeMinutes,
                    "totalPlays" to safePlays,
                    "topArtist" to safeTopArtist,
                    "signatureTitle" to safeSigTitle,
                    "signatureArtist" to safeSigArtist,
                    "accentTheme" to safeTheme,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData).awaitTask()
            } else {
                val updateData = mapOf(
                    "alias" to safeAlias,
                    "bio" to safeBio,
                    "dailyGoalMinutes" to safeGoal,
                    "archetype" to safeArchetype,
                    "totalMinutes" to safeMinutes,
                    "totalPlays" to safePlays,
                    "topArtist" to safeTopArtist,
                    "signatureTitle" to safeSigTitle,
                    "signatureArtist" to safeSigArtist,
                    "accentTheme" to safeTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishSonicBlend(payload: CloudSonicBlendPayload): Result<Unit> {
        val safeCode = payload.blendCode.trim().uppercase()
        val path = "sonicBlends/$safeCode"
        return try {
            val uid = auth.currentUser?.uid
                ?: error("Silakan masuk dengan Google untuk menerbitkan kode Sonic Blend cloud.")
            require(safeCode.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$"))) {
                "Format kode Sonic Blend tidak valid."
            }
            val safeAlias = payload.alias.trim().ifBlank { "Pendengar Kyoutify" }.take(40)
            val safeArch = payload.archetypeTitle.trim().ifBlank { "Arsitek Fokus" }.take(60)
            val safeBadge = payload.badgeCode.trim().ifBlank { "KYO-FC" }.take(16)
            val safePayload = payload.payloadCode.trim().take(1024)
            val safeArtist = payload.topArtist.trim().take(100)
            val safeTheme = payload.accentTheme.takeIf {
                it in setOf("SAGE", "SAND", "LAVENDER", "SLATE")
            } ?: "SAGE"

            val docRef = db.collection("sonicBlends").document(safeCode)
            val existing = runCatching { docRef.get().awaitTask() }.getOrNull()
            if (existing == null || !existing.exists()) {
                val createData = mapOf(
                    "blendCode" to safeCode,
                    "ownerUid" to uid,
                    "alias" to safeAlias,
                    "archetypeTitle" to safeArch,
                    "badgeCode" to safeBadge,
                    "payloadCode" to safePayload,
                    "topArtist" to safeArtist,
                    "accentTheme" to safeTheme,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData).awaitTask()
            } else {
                val updateData = mapOf(
                    "alias" to safeAlias,
                    "archetypeTitle" to safeArch,
                    "badgeCode" to safeBadge,
                    "payloadCode" to safePayload,
                    "topArtist" to safeArtist,
                    "accentTheme" to safeTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchSonicBlendByCode(blendCode: String): Result<CloudSonicBlend?> {
        val safeCode = blendCode.trim().uppercase()
        val path = "sonicBlends/$safeCode"
        return try {
            auth.currentUser?.uid
                ?: error("Masuk dengan Google terlebih dahulu untuk mengambil kode Sonic Blend cloud.")
            require(safeCode.matches(Regex("^[A-Za-z0-9_\\-]{4,32}$"))) {
                "Kode Sonic Blend tidak valid."
            }
            val snap = db.collection("sonicBlends").document(safeCode).get().awaitTask()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(snap.toObject(CloudSonicBlend::class.java))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
