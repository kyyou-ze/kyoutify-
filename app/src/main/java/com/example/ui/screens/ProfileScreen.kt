package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.auth.GoogleAccount
import com.example.data.remote.CloudUserProfile
import com.example.data.repository.ListeningStatsSummary
import com.example.data.repository.SonicBlendResult
import com.example.model.AudioMixerState
import com.example.model.Track
import com.example.ui.CloudProfileState
import com.example.ui.ListenerArchetype
import com.example.ui.components.KyoutifyAlbumArt
import com.example.ui.components.KyoutifyIcons
import com.example.ui.components.LiquidGlassBox
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.components.ProfilePassportExporter
import com.example.ui.components.SonicBlendRenderData
import com.example.ui.components.SonicPassportRenderData
import com.example.ui.computeListenerArchetype
import com.example.ui.theme.BgDeep
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Layar Profil & Paspor Sonic Kyoutify berbalut Liquid Glass:
 * Aura Harmonik berdenyut, Kartu Sonic Blend & Uji Kecocokan Paspor,
 * Radar Selera 5-Sumbu, Tiket Lagu Penanda, Konstelasi Mood, dan Sinkronisasi Cloud.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    account: GoogleAccount?,
    isGoogleConfigured: Boolean,
    googleSetupMessage: String = "",
    cloudProfileState: CloudProfileState,
    isSyncingCloud: Boolean,
    isSigningIn: Boolean,
    mixerState: AudioMixerState,
    allTracks: List<Track>,
    trackIdsWithLyrics: Set<Long>,
    playlistCount: Int,
    listeningStats: ListeningStatsSummary,
    myShareableBlendCode: String = "",
    publishedCloudBlendCode: String? = null,
    sonicBlendResult: SonicBlendResult? = null,
    isLoadingBlend: Boolean = false,
    onBack: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onSyncCloud: () -> Unit,
    onApplyCloudProfile: (CloudUserProfile) -> Unit,
    onUpdateIdentity: (alias: String, bio: String) -> Unit,
    onSetSignatureTrack: (Long?) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onPlayMoodCluster: (List<Track>) -> Unit,
    onPublishCloudBlend: () -> Unit = {},
    onMatchFriendBlend: (String) -> Unit = {},
    onClearBlendResult: () -> Unit = {},
    onFeedback: (String) -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditIdentityDialog by remember { mutableStateOf(false) }
    var showSignaturePicker by remember { mutableStateOf(false) }
    var isExportingPassport by remember { mutableStateOf(false) }
    var isExportingBlend by remember { mutableStateOf(false) }

    val archetype = remember(allTracks, trackIdsWithLyrics, playlistCount, listeningStats.totalMinutes) {
        computeListenerArchetype(
            tracks = allTracks,
            tracksWithLyrics = trackIdsWithLyrics,
            playlistCount = playlistCount,
            totalMinutes = listeningStats.totalMinutes
        )
    }

    val effectiveAlias = remember(mixerState.profileAlias, account) {
        mixerState.profileAlias.ifBlank { account?.displayName ?: "Pendengar Kyoutify" }
    }

    val signatureTrack = remember(allTracks, mixerState.profileSignatureTrackId) {
        allTracks.firstOrNull { it.id == mixerState.profileSignatureTrackId }
    }

    val hiResTrackCount = remember(allTracks) {
        allTracks.count { it.isHiRes || it.formatLabel in setOf("FLAC", "WAV", "ALAC") }
    }

    val moodCounts = remember(allTracks) {
        allTracks.flatMap { it.moodTags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val containerColor = MaterialTheme.colorScheme.primaryContainer

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 8.dp,
            bottom = bottomContentPadding + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Liquid Glass top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassBox(
                    shape = CircleShape,
                    elevated = true,
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PASPOR SONIC",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = primaryColor
                    )
                    Text(
                        text = "Profil Pendengar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LiquidGlassBox(
                    shape = RoundedCornerShape(50),
                    tintColor = primaryColor
                ) {
                    Text(
                        text = archetype.badgeCode,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                        color = primaryColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // 1. Sonic Aura + Asymmetric Identity Pass
        item {
            SonicAuraIdentityCard(
                alias = effectiveAlias,
                bio = mixerState.profileBio,
                account = account,
                archetype = archetype,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                tertiaryColor = tertiaryColor,
                onEditClick = { showEditIdentityDialog = true }
            )
        }

        // 1b. Compact 3-Stat Liquid Glass Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactMetricGlassTile(
                    label = "Menit",
                    value = "${listeningStats.totalMinutes}m",
                    accentColor = primaryColor,
                    modifier = Modifier.weight(1f)
                )
                CompactMetricGlassTile(
                    label = "Putar",
                    value = "${listeningStats.totalPlays}x",
                    accentColor = secondaryColor,
                    modifier = Modifier.weight(1f)
                )
                CompactMetricGlassTile(
                    label = "Hi-Res",
                    value = "$hiResTrackCount",
                    accentColor = tertiaryColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. Kartu Sonic Blend & Uji Kecocokan Paspor
        item {
            SonicBlendCard(
                context = context,
                account = account,
                myShareableBlendCode = myShareableBlendCode,
                publishedCloudBlendCode = publishedCloudBlendCode,
                sonicBlendResult = sonicBlendResult,
                isLoadingBlend = isLoadingBlend,
                isExportingBlend = isExportingBlend,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                onPublishCloudBlend = onPublishCloudBlend,
                onMatchFriendBlend = onMatchFriendBlend,
                onClearBlendResult = onClearBlendResult,
                onPlayBlendPlaylist = onPlayMoodCluster,
                onSaveBlendPng = { result ->
                    if (isExportingBlend) return@SonicBlendCard
                    isExportingBlend = true
                    scope.launch {
                        val saved = ProfilePassportExporter.saveBlendToGallery(
                            context,
                            SonicBlendRenderData(
                                myAlias = effectiveAlias,
                                myArchetype = archetype.title,
                                blendResult = result,
                                primaryColorArgb = primaryColor.toArgb(),
                                secondaryColorArgb = secondaryColor.toArgb(),
                                containerColorArgb = containerColor.toArgb(),
                                bgDeepArgb = BgDeep.toArgb()
                            )
                        )
                        isExportingBlend = false
                        onFeedback(
                            if (saved) "Kartu Sonic Blend tersimpan di Galeri (Pictures/Kyoutify)"
                            else "Gagal menyimpan Kartu Sonic Blend"
                        )
                    }
                },
                onShareBlendPng = { result ->
                    if (isExportingBlend) return@SonicBlendCard
                    isExportingBlend = true
                    scope.launch {
                        val uri = ProfilePassportExporter.createBlendShareUri(
                            context,
                            SonicBlendRenderData(
                                myAlias = effectiveAlias,
                                myArchetype = archetype.title,
                                blendResult = result,
                                primaryColorArgb = primaryColor.toArgb(),
                                secondaryColorArgb = secondaryColor.toArgb(),
                                containerColorArgb = containerColor.toArgb(),
                                bgDeepArgb = BgDeep.toArgb()
                            )
                        )
                        isExportingBlend = false
                        if (uri != null) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(intent, "Bagikan Kartu Sonic Blend Kyoutify")
                            )
                        } else {
                            onFeedback("Gagal menyiapkan Kartu Sonic Blend")
                        }
                    }
                },
                onFeedback = onFeedback
            )
        }

        // 3. Google Account & Firestore Cloud Sync Card
        item {
            CloudAccountCard(
                account = account,
                isGoogleConfigured = isGoogleConfigured,
                googleSetupMessage = googleSetupMessage,
                cloudProfileState = cloudProfileState,
                isSyncingCloud = isSyncingCloud,
                isSigningIn = isSigningIn,
                onSignIn = onGoogleSignIn,
                onSignOut = onGoogleSignOut,
                onSyncNow = onSyncCloud,
                onApplyCloud = onApplyCloudProfile
            )
        }

        // 4. 5-Axis Polar Taste Radar Canvas ("Peta Selera Suara")
        item {
            TasteRadarCard(
                archetype = archetype,
                totalTracks = allTracks.size,
                totalMinutes = listeningStats.totalMinutes,
                topArtist = listeningStats.topArtist,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor
            )
        }

        // 5. Signature Track Vinyl Ticket ("Lagu Penanda Profil")
        item {
            SignatureTrackTicket(
                signatureTrack = signatureTrack,
                hasLibraryTracks = allTracks.isNotEmpty(),
                onPlay = { signatureTrack?.let(onPlayTrack) },
                onPickTrack = { showSignaturePicker = true }
            )
        }

        // 6. Daily Focus Goal Arc + Mood Constellation
        item {
            FocusGoalAndMoodCard(
                totalMinutes = listeningStats.totalMinutes,
                dailyGoalMinutes = mixerState.profileDailyGoalMinutes,
                moodCounts = moodCounts,
                allTracks = allTracks,
                primaryColor = primaryColor,
                onSelectGoal = onSetDailyGoal,
                onPlayMood = onPlayMoodCluster
            )
        }

        // 7. Spotify Wrapped-style Sound Capsule & Format Breakdown
        if (allTracks.isNotEmpty()) {
            item {
                SoundCapsuleCard(
                    allTracks = allTracks,
                    mostPlayedTracks = listeningStats.mostPlayedTracks,
                    tracksWithLyricsCount = trackIdsWithLyrics.size,
                    primaryColor = primaryColor,
                    onPlayTopFive = { topFive -> onPlayMoodCluster(topFive) },
                    onPlayTrack = onPlayTrack
                )
            }
        }

        // 8. Export Sonic Passport Card (Gallery / Share)
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                tintColor = primaryColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = primaryColor
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kartu Paspor Pendengar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ekspor radar selera dan lagu penandamu menjadi kartu PNG estetik.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val renderData = SonicPassportRenderData(
                        alias = effectiveAlias,
                        bio = mixerState.profileBio,
                        archetype = archetype,
                        totalMinutes = listeningStats.totalMinutes,
                        totalTracks = allTracks.size,
                        topArtist = listeningStats.topArtist,
                        signatureTitle = signatureTrack?.title,
                        signatureArtist = signatureTrack?.artist,
                        primaryColorArgb = primaryColor.toArgb(),
                        containerColorArgb = containerColor.toArgb(),
                        bgDeepArgb = BgDeep.toArgb()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassButton(
                            onClick = {
                                if (isExportingPassport) return@LiquidGlassButton
                                isExportingPassport = true
                                scope.launch {
                                    val saved = ProfilePassportExporter.saveToGallery(context, renderData)
                                    isExportingPassport = false
                                    onFeedback(
                                        if (saved) "Paspor Sonic tersimpan di Galeri (Pictures/Kyoutify)"
                                        else "Gagal menyimpan Paspor Sonic"
                                    )
                                }
                            },
                            enabled = !isExportingPassport,
                            prominent = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_passport_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Simpan PNG", maxLines = 1)
                        }

                        LiquidGlassButton(
                            onClick = {
                                if (isExportingPassport) return@LiquidGlassButton
                                isExportingPassport = true
                                scope.launch {
                                    val uri = ProfilePassportExporter.createShareUri(context, renderData)
                                    isExportingPassport = false
                                    if (uri != null) {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(intent, "Bagikan Paspor Sonic Kyoutify")
                                        )
                                    } else {
                                        onFeedback("Gagal menyiapkan kartu Paspor Sonic")
                                    }
                                }
                            },
                            enabled = !isExportingPassport,
                            prominent = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_passport_button")
                        ) {
                            Icon(KyoutifyIcons.ShareCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bagikan", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showEditIdentityDialog) {
        var aliasInput by remember { mutableStateOf(mixerState.profileAlias.ifBlank { effectiveAlias }) }
        var bioInput by remember { mutableStateOf(mixerState.profileBio) }
        Dialog(onDismissRequest = { showEditIdentityDialog = false }) {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ubah Identitas Sonic",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    LiquidGlassTextField(
                        value = aliasInput,
                        onValueChange = { if (it.length <= 40) aliasInput = it },
                        label = { Text("Nama Alias") }
                    )
                    LiquidGlassTextField(
                        value = bioInput,
                        onValueChange = { if (it.length <= 180) bioInput = it },
                        label = { Text("Catatan / Bio Singkat") },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassButton(
                            onClick = { showEditIdentityDialog = false },
                            prominent = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batal")
                        }
                        LiquidGlassButton(
                            onClick = {
                                onUpdateIdentity(aliasInput, bioInput)
                                showEditIdentityDialog = false
                                onFeedback("Identitas profil diperbarui")
                            },
                            prominent = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }

    if (showSignaturePicker) {
        ModalBottomSheet(
            onDismissRequest = { showSignaturePicker = false },
            containerColor = SurfaceElevated.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pilih Lagu Penanda",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (signatureTrack != null) {
                        LiquidGlassPill(
                            selected = false,
                            onClick = {
                                onSetSignatureTrack(null)
                                showSignaturePicker = false
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Lepas", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
                if (allTracks.isEmpty()) {
                    Text(
                        text = "Belum ada lagu di koleksi lokal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allTracks, key = { it.id }) { track ->
                            val selected = track.id == mixerState.profileSignatureTrackId
                            LiquidGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = primaryColor,
                                elevated = selected,
                                onClick = {
                                    onSetSignatureTrack(track.id)
                                    showSignaturePicker = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    KyoutifyAlbumArt(
                                        artworkUri = track.artworkUri,
                                        contentDescription = null,
                                        size = 44.dp,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Terpilih",
                                            tint = primaryColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricGlassTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        tintColor = accentColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SonicBlendCard(
    context: Context,
    account: GoogleAccount?,
    myShareableBlendCode: String,
    publishedCloudBlendCode: String?,
    sonicBlendResult: SonicBlendResult?,
    isLoadingBlend: Boolean,
    isExportingBlend: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    onPublishCloudBlend: () -> Unit,
    onMatchFriendBlend: (String) -> Unit,
    onClearBlendResult: () -> Unit,
    onPlayBlendPlaylist: (List<Track>) -> Unit,
    onSaveBlendPng: (SonicBlendResult) -> Unit,
    onShareBlendPng: (SonicBlendResult) -> Unit,
    onFeedback: (String) -> Unit
) {
    var friendCodeInput by remember { mutableStateOf("") }
    val codeToShare = publishedCloudBlendCode ?: myShareableBlendCode

    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        tintColor = secondaryColor,
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_sonic_blend_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassBox(
                    shape = RoundedCornerShape(14.dp),
                    tintColor = secondaryColor,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = KyoutifyIcons.BlendOrbit,
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SONIC BLEND",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = secondaryColor
                    )
                    Text(
                        text = "Kartu Duet & Kecocokan Paspor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "Tukar kode Paspor Sonic secara offline (KYB1) atau lewat Cloud pendek untuk melihat kecocokan rasa musik kalian dan membuat playlist gabungan otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Shareable code preview box
            if (codeToShare.isNotBlank()) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(16.dp),
                    tintColor = primaryColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (publishedCloudBlendCode != null) "KODE CLOUD PENDEK" else "KODE PASPOR OFFLINE",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = primaryColor
                            )
                            Text(
                                text = if (publishedCloudBlendCode != null) "Firestore Aktif" else "Siap Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = codeToShare,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    onClick = {
                        if (codeToShare.isBlank()) return@LiquidGlassButton
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Kyoutify Sonic Blend", codeToShare))
                        onFeedback("Kode Sonic Blend disalin ke clipboard")
                    },
                    enabled = codeToShare.isNotBlank(),
                    prominent = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_blend_code_button")
                ) {
                    Text("Salin Kode", maxLines = 1)
                }
                LiquidGlassButton(
                    onClick = {
                        if (codeToShare.isBlank()) return@LiquidGlassButton
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Uji kecocokan Paspor Sonic Kyoutify denganku! Tempel kode ini di menu Profil:\n$codeToShare"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan Kode Sonic Blend"))
                    },
                    enabled = codeToShare.isNotBlank(),
                    prominent = true,
                    accentColor = secondaryColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_blend_code_button")
                ) {
                    Text("Kirim Kode", maxLines = 1)
                }
            }

            if (account != null) {
                LiquidGlassButton(
                    onClick = onPublishCloudBlend,
                    enabled = !isLoadingBlend,
                    prominent = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_cloud_blend_button")
                ) {
                    Text(
                        if (publishedCloudBlendCode != null) {
                            "Perbarui Kode Cloud ($publishedCloudBlendCode)"
                        } else {
                            "Terbitkan Kode Cloud Pendek (KYB...)"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Friend Code Input + Paste + Match
            LiquidGlassTextField(
                value = friendCodeInput,
                onValueChange = { friendCodeInput = it },
                placeholder = { Text("Tempel kode KYB1:... atau kode cloud KYB...") },
                accentColor = secondaryColor,
                trailingIcon = {
                    if (friendCodeInput.isNotBlank()) {
                        IconButton(
                            onClick = { friendCodeInput = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus kode")
                        }
                    }
                },
                modifier = Modifier.testTag("friend_blend_code_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                        if (pasted.isNotBlank()) {
                            friendCodeInput = pasted
                        } else {
                            onFeedback("Clipboard kosong")
                        }
                    },
                    prominent = false,
                    modifier = Modifier.testTag("paste_blend_code_button")
                ) {
                    Text("Tempel", maxLines = 1)
                }

                LiquidGlassButton(
                    onClick = { onMatchFriendBlend(friendCodeInput) },
                    enabled = !isLoadingBlend && friendCodeInput.isNotBlank(),
                    prominent = true,
                    accentColor = secondaryColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("match_friend_blend_button")
                ) {
                    if (isLoadingBlend) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isLoadingBlend) "Menghitung…" else "Uji Kecocokan", maxLines = 1)
                }
            }

            // Blend Match Result
            if (sonicBlendResult != null) {
                SonicBlendResultSection(
                    result = sonicBlendResult,
                    primaryColor = primaryColor,
                    secondaryColor = secondaryColor,
                    isExportingBlend = isExportingBlend,
                    onPlayBlendPlaylist = { onPlayBlendPlaylist(sonicBlendResult.blendedTracks) },
                    onSaveBlendPng = { onSaveBlendPng(sonicBlendResult) },
                    onShareBlendPng = { onShareBlendPng(sonicBlendResult) },
                    onClear = onClearBlendResult
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SonicBlendResultSection(
    result: SonicBlendResult,
    primaryColor: Color,
    secondaryColor: Color,
    isExportingBlend: Boolean,
    onPlayBlendPlaylist: () -> Unit,
    onSaveBlendPng: () -> Unit,
    onShareBlendPng: () -> Unit,
    onClear: () -> Unit
) {
    val animatedPct by animateFloatAsState(
        targetValue = result.compatibilityPercent / 100f,
        animationSpec = tween(700),
        label = "blend_compat_gauge"
    )

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        tintColor = primaryColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sonic_blend_result_panel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        val pad = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                        drawArc(
                            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedPct,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${result.compatibilityPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryColor
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.friend.alias,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = result.duetTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryColor
                    )
                    Text(
                        text = result.duetSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onClear,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup hasil blend")
                }
            }

            // Dual 5-Axis Bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PERBANDINGAN 5 SUMBU SELERA",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                result.axisComparisons.forEach { axis ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = axis.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kamu ${(axis.myScore * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = primaryColor
                            )
                            Text(
                                text = "${result.friend.alias.take(14)} ${(axis.friendScore * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = secondaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LinearProgressIndicator(
                            progress = { axis.myScore.coerceIn(0f, 1f) },
                            color = primaryColor,
                            trackColor = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        LinearProgressIndicator(
                            progress = { axis.friendScore.coerceIn(0f, 1f) },
                            color = secondaryColor,
                            trackColor = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            if (result.sharedMoods.isNotEmpty() || result.sharedArtists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    result.sharedArtists.forEach { artist ->
                        CapsuleStatBadge("Artis Sama: $artist")
                    }
                    result.sharedMoods.forEach { mood ->
                        CapsuleStatBadge("Mood: $mood")
                    }
                }
            }

            if (result.blendedTracks.isNotEmpty()) {
                LiquidGlassButton(
                    onClick = onPlayBlendPlaylist,
                    prominent = true,
                    accentColor = primaryColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_sonic_blend_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Putar Playlist Blend (${result.blendedTracks.size} lagu)", maxLines = 1)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassButton(
                    onClick = onSaveBlendPng,
                    enabled = !isExportingBlend,
                    prominent = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_blend_png_button")
                ) {
                    Text("Simpan PNG", maxLines = 1)
                }
                LiquidGlassButton(
                    onClick = onShareBlendPng,
                    enabled = !isExportingBlend,
                    prominent = true,
                    accentColor = secondaryColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_blend_png_button")
                ) {
                    Text("Bagikan Blend", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SonicAuraIdentityCard(
    alias: String,
    bio: String,
    account: GoogleAccount?,
    archetype: ListenerArchetype,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    val fallback = painterResource(id = R.drawable.ic_kyoutify_emblem)
    val transition = rememberInfiniteTransition(label = "sonicAura")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraPhase"
    )

    LiquidGlassCard(
        shape = RoundedCornerShape(28.dp),
        tintColor = primaryColor,
        elevated = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Harmonic Aura Canvas surrounding Avatar
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val baseRadius = size.minDimension * 0.34f
                        val rings = listOf(
                            Triple(baseRadius + 10f, primaryColor.copy(alpha = 0.45f), 0f),
                            Triple(baseRadius + 18f, secondaryColor.copy(alpha = 0.32f), 2.1f),
                            Triple(baseRadius + 24f, tertiaryColor.copy(alpha = 0.24f), 4.2f)
                        )
                        rings.forEach { (r, ringColor, offset) ->
                            val path = Path()
                            val steps = 48
                            for (step in 0..steps) {
                                val angle = (2.0 * PI * step / steps).toFloat()
                                val wobble = sin(angle * 3f + phase + offset) * 3.2f +
                                    cos(angle * 2f - phase) * 2.2f
                                val rad = r + wobble
                                val x = center.x + rad * cos(angle)
                                val y = center.y + rad * sin(angle)
                                if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            path.close()
                            drawPath(path, color = ringColor, style = Stroke(width = 2.2f))
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.65f)),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (account?.photoUrl != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(account.photoUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Foto profil $alias",
                                    placeholder = fallback,
                                    error = fallback,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = alias.trim().take(2).uppercase().ifBlank { "KY" },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FrauncesFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = alias,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FrauncesFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_profile_identity_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Ubah alias dan bio",
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = archetype.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = archetype.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun CloudAccountCard(
    account: GoogleAccount?,
    isGoogleConfigured: Boolean,
    googleSetupMessage: String,
    cloudProfileState: CloudProfileState,
    isSyncingCloud: Boolean,
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onApplyCloud: (CloudUserProfile) -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (account != null) account.email.ifBlank { account.displayName }
                        else "Sinkronisasi Cloud & Akun Google",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val syncStatus = when {
                        account == null && !isGoogleConfigured ->
                            googleSetupMessage.ifBlank { "Konfigurasi Firebase belum aktif untuk login Google." }
                        account == null -> "Offline-first — masuk dengan Google untuk menyimpan Paspor Sonic di Firestore."
                        cloudProfileState is CloudProfileState.Loading -> "Memeriksa profil cloud…"
                        cloudProfileState is CloudProfileState.Error -> cloudProfileState.message
                        cloudProfileState is CloudProfileState.Ready && cloudProfileState.profile != null ->
                            "Tersinkron ke Firestore (${cloudProfileState.profile.totalMinutes} menit tercatat)"
                        else -> "Siap disinkronkan ke Firestore"
                    }
                    Text(
                        text = syncStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cloudProfileState is CloudProfileState.Error || (account == null && !isGoogleConfigured)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            if (account == null) {
                LiquidGlassButton(
                    onClick = onSignIn,
                    enabled = !isSigningIn,
                    prominent = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_google_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isSigningIn) "Menghubungkan…" else "Masuk dengan Google")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        onClick = onSyncNow,
                        enabled = !isSyncingCloud,
                        prominent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sync_cloud_profile_button")
                    ) {
                        if (isSyncingCloud) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sinkronkan ke Firestore")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cloudProfileState is CloudProfileState.Ready && cloudProfileState.profile != null) {
                            LiquidGlassButton(
                                onClick = { onApplyCloud(cloudProfileState.profile) },
                                prominent = false,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Muat Cloud", maxLines = 1)
                            }
                        }
                        LiquidGlassButton(
                            onClick = onSignOut,
                            prominent = false,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Keluar", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasteRadarCard(
    archetype: ListenerArchetype,
    totalTracks: Int,
    totalMinutes: Long,
    topArtist: String?,
    primaryColor: Color,
    secondaryColor: Color
) {
    val density = LocalDensity.current
    val labelTextSizePx = remember(density) { with(density) { 11.sp.toPx() } }
    val labelColorArgb = remember { TextPrimary.toArgb() }

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        tintColor = primaryColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = primaryColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Peta Selera Suara",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Dihitung langsung dari $totalTracks lagu • $totalMinutes menit dengar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5-Axis Polar Radar Canvas dengan label sumbu di setiap titik sudut pentagon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(252.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f + 4.dp.toPx()
                    val maxR = size.minDimension * 0.30f
                    val labelR = maxR + 22.dp.toPx()
                    val axes = archetype.axes
                    val count = axes.size

                    // Web rings
                    listOf(0.35f, 0.68f, 1f).forEach { scale ->
                        val ringPath = Path()
                        for (i in 0 until count) {
                            val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                            val x = cx + (maxR * scale * cos(angle)).toFloat()
                            val y = cy + (maxR * scale * sin(angle)).toFloat()
                            if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                        }
                        ringPath.close()
                        drawPath(
                            path = ringPath,
                            color = Color.White.copy(alpha = 0.16f),
                            style = Stroke(width = 1.5f)
                        )
                    }

                    // Spokes + Vertex Labels
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = labelColorArgb
                        textSize = labelTextSizePx
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    for (i in 0 until count) {
                        val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                        val cosA = cos(angle).toFloat()
                        val sinA = sin(angle).toFloat()
                        val ex = cx + maxR * cosA
                        val ey = cy + maxR * sinA
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(cx, cy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.2f
                        )
                        val lx = cx + labelR * cosA
                        val ly = cy + labelR * sinA
                        paint.textAlign = when {
                            cosA > 0.25f -> android.graphics.Paint.Align.LEFT
                            cosA < -0.25f -> android.graphics.Paint.Align.RIGHT
                            else -> android.graphics.Paint.Align.CENTER
                        }
                        val yBaselineOffset = when {
                            sinA < -0.5f -> -4.dp.toPx()
                            sinA > 0.5f -> 12.dp.toPx()
                            else -> 4.dp.toPx()
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            axes[i].first,
                            lx,
                            ly + yBaselineOffset,
                            paint
                        )
                    }

                    // Data polygon
                    val dataPath = Path()
                    val points = mutableListOf<Offset>()
                    axes.forEachIndexed { i, (_, value) ->
                        val angle = (-PI / 2.0) + (2.0 * PI * i / count)
                        val r = maxR * value.coerceIn(0.15f, 1f)
                        val pt = Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
                        points.add(pt)
                        if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                    }
                    dataPath.close()

                    drawPath(dataPath, color = primaryColor.copy(alpha = 0.30f))
                    drawPath(
                        dataPath,
                        color = primaryColor,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                    points.forEach { pt ->
                        drawCircle(color = secondaryColor, radius = 6f, center = pt)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                archetype.axes.forEach { (label, score) ->
                    CapsuleStatBadge("$label ${(score * 100).toInt()}%")
                }
            }

            if (!topArtist.isNullOrBlank()) {
                Text(
                    text = "Artis paling sering diputar: $topArtist",
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryColor
                )
            }
        }
    }
}

@Composable
private fun SignatureTrackTicket(
    signatureTrack: Track?,
    hasLibraryTracks: Boolean,
    onPlay: () -> Unit,
    onPickTrack: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (signatureTrack != null) {
                KyoutifyAlbumArt(
                    artworkUri = signatureTrack.artworkUri,
                    contentDescription = "Sampul ${signatureTrack.title}",
                    size = 60.dp,
                    shape = RoundedCornerShape(14.dp)
                )
            } else {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LAGU PENANDA PROFIL",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = signatureTrack?.title ?: "Belum ada lagu disematkan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = signatureTrack?.artist
                        ?: if (hasLibraryTracks) "Ketuk Pilih untuk menyematkan lagu favoritmu"
                        else "Tambahkan lagu lokal terlebih dahulu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (signatureTrack != null) {
                LiquidGlassIconButton(
                    onClick = onPlay,
                    size = 48.dp,
                    active = true,
                    modifier = Modifier.testTag("play_signature_track_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Putar lagu penanda",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            LiquidGlassPill(
                selected = false,
                enabled = hasLibraryTracks,
                onClick = onPickTrack,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (signatureTrack == null) "Pilih" else "Ganti",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusGoalAndMoodCard(
    totalMinutes: Long,
    dailyGoalMinutes: Int,
    moodCounts: List<Map.Entry<String, Int>>,
    allTracks: List<Track>,
    primaryColor: Color,
    onSelectGoal: (Int) -> Unit,
    onPlayMood: (List<Track>) -> Unit
) {
    val progress = (totalMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(10).toFloat()).coerceIn(0f, 1f)

    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 8.dp.toPx()
                        val pad = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = Color.White.copy(alpha = 0.1f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primaryColor,
                            startAngle = 140f,
                            sweepAngle = 260f * progress,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = primaryColor
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Target Fokus Dengar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$totalMinutes / $dailyGoalMinutes menit target pilihanmu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(25, 50, 90, 120).forEach { goal ->
                            val selected = goal == dailyGoalMinutes
                            LiquidGlassPill(
                                selected = selected,
                                onClick = { onSelectGoal(goal) },
                                accentColor = primaryColor
                            ) {
                                Text(
                                    text = "${goal}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (moodCounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Konstelasi Mood Koleksi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moodCounts.forEach { (mood, count) ->
                            val matching = allTracks.filter { mood in it.moodTags }
                            LiquidGlassPill(
                                selected = false,
                                onClick = { if (matching.isNotEmpty()) onPlayMood(matching) },
                                accentColor = primaryColor
                            ) {
                                Text(
                                    text = "$mood • $count",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundCapsuleCard(
    allTracks: List<Track>,
    mostPlayedTracks: List<Track>,
    tracksWithLyricsCount: Int,
    primaryColor: Color,
    onPlayTopFive: (List<Track>) -> Unit,
    onPlayTrack: (Track) -> Unit
) {
    val topTracks = remember(mostPlayedTracks) { mostPlayedTracks.take(5) }
    val hiResCount = remember(allTracks) {
        allTracks.count { it.isHiRes || it.formatLabel in setOf("FLAC", "WAV", "ALAC") }
    }
    val topFormats = remember(allTracks) {
        allTracks.mapNotNull { it.formatLabel?.takeIf { f -> f.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_sound_capsule_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KAPSUL SUARA",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = primaryColor
                    )
                    Text(
                        text = "Jejak Lagu & Format Audio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (topTracks.isNotEmpty()) {
                    LiquidGlassPill(
                        selected = true,
                        onClick = { onPlayTopFive(topTracks) },
                        accentColor = primaryColor,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Putar Top ${topTracks.size}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topFormats.forEach { (fmt, count) ->
                    CapsuleStatBadge("$fmt • $count")
                }
                if (hiResCount > 0) {
                    CapsuleStatBadge("Hi-Res • $hiResCount")
                }
                if (tracksWithLyricsCount > 0) {
                    CapsuleStatBadge("Lirik • $tracksWithLyricsCount")
                }
            }

            if (topTracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topTracks.forEachIndexed { index, track ->
                        LiquidGlassCard(
                            shape = RoundedCornerShape(14.dp),
                            onClick = { onPlayTrack(track) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = primaryColor,
                                    modifier = Modifier.width(28.dp)
                                )
                                KyoutifyAlbumArt(
                                    artworkUri = track.artworkUri,
                                    contentDescription = null,
                                    size = 38.dp,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${track.playCount}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Putar beberapa lagu untuk membentuk peringkat Top 5 otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CapsuleStatBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated.copy(alpha = 0.7f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
