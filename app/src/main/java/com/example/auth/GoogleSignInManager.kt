package com.example.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class GoogleAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?
)

/**
 * Login Google memakai Credential Manager, lalu kredensialnya ditukar ke Firebase Auth.
 *
 * Aplikasi tetap bisa dipakai tanpa konfigurasi: tombol masuk akan menampilkan
 * pesan panduan, bukan menyebabkan crash.
 */
class GoogleSignInManager(private val appContext: Context) {

    private val webClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()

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

    init {
        auth?.addAuthStateListener { firebaseAuth ->
            _account.value = firebaseAuth.currentUser?.toAccount()
        }
    }

    val setupMessage: String
        get() = "Tambahkan google-services.json dan isi GOOGLE_WEB_CLIENT_ID di .env terlebih dahulu"

    suspend fun signIn(activityContext: Context): Result<GoogleAccount> {
        val firebaseAuth = auth
        if (!isConfigured || firebaseAuth == null) {
            return Result.failure(IllegalStateException(setupMessage))
        }

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val response = try {
                withContext(Dispatchers.Main) {
                    credentialManager.getCredential(
                        request = buildRequest(filterAuthorized = true),
                        context = activityContext
                    )
                }
            } catch (e: NoCredentialException) {
                // Belum pernah masuk: tampilkan semua akun Google di perangkat.
                withContext(Dispatchers.Main) {
                    credentialManager.getCredential(
                        request = buildRequest(filterAuthorized = false),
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
            val authResult = withContext(Dispatchers.IO) {
                Tasks.await(firebaseAuth.signInWithCredential(firebaseCredential))
            }
            val signedIn = authResult.user?.toAccount()
                ?: return Result.failure(IllegalStateException("Gagal membaca profil Google"))
            _account.value = signedIn
            Result.success(signedIn)
        } catch (e: GetCredentialException) {
            Result.failure(IllegalArgumentException("Masuk Google dibatalkan atau tidak tersedia"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth?.signOut()
        _account.value = null
    }

    private fun buildRequest(filterAuthorized: Boolean): GetCredentialRequest {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(filterAuthorized)
            .setAutoSelectEnabled(filterAuthorized)
            .build()
        return GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
    }

    private fun FirebaseUser.toAccount(): GoogleAccount = GoogleAccount(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore('@')?.replaceFirstChar { it.uppercase() }
            ?: "Pengguna Google",
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString()
    )
}
