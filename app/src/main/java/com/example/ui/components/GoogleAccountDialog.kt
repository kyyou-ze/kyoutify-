package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.auth.GoogleAccount
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/** Panel akun Google: masuk, lihat profil, sinkronisasi Firestore, atau keluar. */
@Composable
fun GoogleAccountDialog(
    account: GoogleAccount?,
    isConfigured: Boolean,
    setupMessage: String,
    isBusy: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Akun Google & Cloud",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )

                if (account != null) {
                    Text(
                        text = account.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = account.email.ifBlank { "Email tidak tersedia" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "Terhubung dengan Firebase Auth & siap menyinkronkan Paspor Sonic ke Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else if (isConfigured) {
                    Text(
                        text = "Masuk dengan akun Google untuk menyimpan Paspor Sonic dan statistik pendengarmu di cloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = setupMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassButton(
                        onClick = onDismiss,
                        prominent = false,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tutup")
                    }
                    when {
                        account != null -> LiquidGlassButton(
                            onClick = onSignOut,
                            prominent = false,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Keluar")
                        }
                        isConfigured -> LiquidGlassButton(
                            onClick = onSignIn,
                            enabled = !isBusy,
                            prominent = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isBusy) "Memproses…" else "Masuk Google")
                        }
                    }
                }
            }
        }
    }
}
