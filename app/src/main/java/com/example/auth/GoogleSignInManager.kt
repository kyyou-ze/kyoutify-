package com.example.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?
)

/**
 * Autentikasi Google via Jetpack Credential Manager (`GetSignInWithGoogleOption`),
 * terhubung ke Firebase Auth menggunakan `R.string.default_web_client_id` dari google-services.json.
 */
class GoogleSignInManager(private val appContext: Context) {

    private val webClientId: String = runCatching {
        appContext.getString(R.string.default_web_client_id).trim()
    }.getOrDefault("")

    val isConfigured: Boolean =
        appContext.resources.getIdentifier("google_app_id", "string", appContext.packageName) != 0 &&
            webClientId.isNotBlank() &&
            !webClientId.startsWith("YOUR_") &&
            !webClientId.startsWith("MY_")

    private val auth: FirebaseAuth? = if (!isConfigured) {
        null
    } else {
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            FirebaseAuth.getInstance()
        }.getOrNull()
    }

    private val _account = MutableStateFlow(auth?.currentUser?.toAccount())
    val account: StateFlow<GoogleAccount?> = _account.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _account.value = firebaseAuth.currentUser?.toAccount()
    }

    init {
        auth?.addAuthStateListener(authListener)
    }

    val setupMessage: String
        get() = "Login Google gagal karena konfigurasi Firebase (google-services.json) belum terpasang pada aplikasi."

    /**
     * Alur login Google interaktif berbasis tombol menggunakan `GetSignInWithGoogleOption`.
     */
    suspend fun signIn(activityContext: Context): Result<GoogleAccount> {
        val firebaseAuth = auth
        if (!isConfigured || firebaseAuth == null) {
            return Result.failure(IllegalStateException(setupMessage))
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val response = try {
                withContext(Dispatchers.Main) {
                    credentialManager.getCredential(
                        request = request,
                        context = activityContext
                    )
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credential available via SignInWithGoogle, retrying GoogleIdOption", e)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setServerClientId(webClientId)
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                withContext(Dispatchers.Main) {
                    credentialManager.getCredential(
                        request = fallbackRequest,
                        context = activityContext
                    )
                }
            }

            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalArgumentException("Kredensial Google tidak dikenali"))
            }

            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
            val authResult = firebaseAuth.signInWithCredential(firebaseCredential).awaitTask()
            val signedIn = authResult.user?.toAccount()
                ?: return Result.failure(IllegalStateException("Gagal membaca profil Google dari Firebase"))
            _account.value = signedIn
            Result.success(signedIn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled or SHA-1/OAuth rejected Google sign-in", e)
            Result.failure(
                IllegalArgumentException(
                    "Login Google dibatalkan atau sertifikat SHA-1 aplikasi belum cocok di Firebase."
                )
            )
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials found on device", e)
            Result.failure(IllegalStateException("Tidak ada akun Google aktif di perangkat ini."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in error", e)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message
            Result.failure(
                IllegalArgumentException(
                    detail?.let { "Gagal autentikasi Google: $it" }
                        ?: "Gagal memproses kredensial Google."
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google auth error", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.let { "Autentikasi Firebase gagal: $it" }
                        ?: "Gagal menghubungkan akun Google ke Firebase."
                )
            )
        }
    }

    /**
     * Keluar dari sesi Firebase & membersihkan state Credential Manager dalam konteks NonCancellable.
     */
    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(
                    ClearCredentialStateRequest()
                )
            }.onFailure { err ->
                Log.w(TAG, "Failed clearing credential state on sign-out", err)
            }
            auth?.signOut()
            _account.value = null
        }
    }

    private fun FirebaseUser.toAccount(): GoogleAccount = GoogleAccount(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
            ?: "Pendengar Kyoutify",
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString()
    )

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

    private companion object {
        const val TAG = "Auth"
    }
}
