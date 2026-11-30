package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaItem
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.KalarBlack
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailsScreen(
    language: AppLanguage,
    media: MediaItem?,
    isInMyList: Boolean,
    onToggleMyList: (String) -> Unit,
    onPlayStream: (mediaId: String, episodeId: String?, title: String, streamUrl: String, subtitleUrl: String?) -> Unit,
    onBack: () -> Unit
) {
    val colors = KalarTheme.colors
    val context = LocalContext.current
    val copy = remember(language) { AppStrings.forLanguage(language) }
    val highlight = if (colors.isDark) colors.gold else colors.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("movie_details_screen")
    ) {
        MovingCinemaLightOverlay(intensity = 0.75f)

        if (media == null) {
            Cinematic3DCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = copy.noContentMessage,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Cinematic3DButton(onClick = onBack, height = 44.dp) {
                        Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(colors.cardElevated)
            ) {
                MediaArtwork(
                    imageUrl = media.backdropUrl ?: media.posterUrl,
                    localFallbackRes = media.localBackdropRes ?: media.localPosterRes,
                    contentDescription = media.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    KalarBlack.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    colors.background
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(KalarBlack.copy(alpha = 0.72f))
                        .border(1.dp, colors.gold.copy(alpha = 0.55f), CircleShape)
                        .testTag("details_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.gold
                    )
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                media.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = sub, style = MaterialTheme.typography.bodyLarge, color = highlight)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    media.releaseYear?.let { year ->
                        Text(
                            text = year.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    media.rating?.let { rating ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = highlight, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", rating),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    media.quality?.takeIf { it.isNotBlank() }?.let { quality ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.accent.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("details_quality_badge")
                        ) {
                            Text(
                                text = quality.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = highlight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (!media.subtitleUrl.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.borderSubtle),
                            modifier = Modifier.testTag("details_subtitle_badge")
                        ) {
                            Text(
                                text = copy.subtitleAvailableLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (media.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        media.genres.forEach { genre ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = colors.cardSurface,
                                border = BorderStroke(1.dp, colors.borderSubtle)
                            ) {
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = highlight,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Cinematic3DButton(
                        onClick = {
                            val firstPlayableEpisode = media.episodes.firstOrNull { !it.streamUrl.isNullOrBlank() }
                            val playableUrl = media.streamUrl?.takeIf { it.isNotBlank() }
                                ?: firstPlayableEpisode?.streamUrl
                            val firstEpId = if (media.streamUrl.isNullOrBlank()) firstPlayableEpisode?.id else null
                            val resolvedSubtitleUrl = if (firstEpId != null) {
                                firstPlayableEpisode?.subtitleUrl ?: media.subtitleUrl
                            } else {
                                media.subtitleUrl
                            }
                            if (!playableUrl.isNullOrBlank()) {
                                onPlayStream(media.id, firstEpId, media.title, playableUrl, resolvedSubtitleUrl)
                            } else {
                                Toast.makeText(context, copy.noStreamUrlMessage, Toast.LENGTH_LONG).show()
                            }
                        },
                        height = 50.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("details_play_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = KalarWhite)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.watchNow, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onToggleMyList(media.id) },
                        border = BorderStroke(1.2.dp, highlight),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("details_my_list_button")
                    ) {
                        Icon(
                            imageVector = if (isInMyList) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = if (isInMyList) copy.addedToList else copy.addToList,
                            tint = highlight
                        )
                    }
                }

                if (media.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = media.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                }

                if (media.episodes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = copy.episodesLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = highlight
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        media.episodes.forEach { ep ->
                            Cinematic3DCard(
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(14.dp),
                                onClick = {
                                    if (!ep.streamUrl.isNullOrBlank()) {
                                        onPlayStream(
                                            media.id,
                                            ep.id,
                                            "${media.title} • S${ep.season}E${ep.episodeNumber}",
                                            ep.streamUrl,
                                            ep.subtitleUrl ?: media.subtitleUrl
                                        )
                                    } else {
                                        Toast.makeText(context, copy.noStreamUrlMessage, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = KalarWhite)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "S${ep.season} E${ep.episodeNumber} — ${ep.title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary
                                        )
                                        ep.durationMinutes?.let { mins ->
                                            Text(
                                                text = "$mins min",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
