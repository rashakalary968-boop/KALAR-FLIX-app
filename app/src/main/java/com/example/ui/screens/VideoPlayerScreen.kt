package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.prefs.SubtitleLanguageOption
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.KalarLoadingIndicator
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.KalarBlack
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite
import kotlinx.coroutines.delay

private const val PREVIEW_DURATION_MS = 120_000L

private data class QualityOption(
    val label: String,
    val maxHeight: Int?
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    language: AppLanguage,
    title: String,
    streamUrl: String,
    subtitleUrl: String? = null,
    subtitleLanguage: SubtitleLanguageOption = SubtitleLanguageOption.AUTO,
    resumePlaybackEnabled: Boolean = true,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val colors = KalarTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val copy = remember(language) { AppStrings.forLanguage(language) }
    val trimmedStreamUrl = remember(streamUrl) { streamUrl.trim() }
    val isPreviewStream = remember(trimmedStreamUrl) { trimmedStreamUrl.startsWith("preview://") }
    val isPlayableHttpUrl = remember(trimmedStreamUrl) {
        trimmedStreamUrl.startsWith("https://", ignoreCase = true) ||
            trimmedStreamUrl.startsWith("http://", ignoreCase = true)
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(!isPreviewStream && isPlayableHttpUrl) }
    var playbackError by remember(trimmedStreamUrl) {
        mutableStateOf(
            if (!isPreviewStream && !isPlayableHttpUrl) copy.invalidStreamUrlMessage else null
        )
    }
    var durationMs by remember { mutableLongStateOf(if (isPreviewStream) PREVIEW_DURATION_MS else 0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }

    val defaultQualities = remember(copy.autoQualityLabel) {
        listOf(
            QualityOption(copy.autoQualityLabel, null),
            QualityOption("1080p", 1080),
            QualityOption("720p", 720),
            QualityOption("480p", 480)
        )
    }
    var qualityOptions by remember(defaultQualities) { mutableStateOf(defaultQualities) }
    var selectedQuality by remember(defaultQualities) { mutableStateOf(defaultQualities.first()) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }

    val trackSelector = remember {
        DefaultTrackSelector(context)
    }

    // Apply subtitle preference cleanly via Media3 DefaultTrackSelector
    LaunchedEffect(subtitleLanguage) {
        val builder = trackSelector.buildUponParameters()
        when (subtitleLanguage) {
            SubtitleLanguageOption.OFF -> builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            SubtitleLanguageOption.AUTO -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                builder.setPreferredTextLanguage(null)
            }
            SubtitleLanguageOption.KU,
            SubtitleLanguageOption.AR,
            SubtitleLanguageOption.EN -> {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                builder.setPreferredTextLanguage(subtitleLanguage.isoCode)
            }
        }
        trackSelector.parameters = builder.build()
    }

    val exoPlayer: ExoPlayer? = remember(trimmedStreamUrl, subtitleUrl, isPreviewStream, isPlayableHttpUrl) {
        if (isPreviewStream || !isPlayableHttpUrl) {
            null
        } else {
            val mediaItemBuilder = MediaItem.Builder().setUri(trimmedStreamUrl)
            val cleanSubUrl = subtitleUrl?.trim().orEmpty()
            if (cleanSubUrl.startsWith("https://", ignoreCase = true) ||
                cleanSubUrl.startsWith("http://", ignoreCase = true)
            ) {
                val mimeType = when {
                    cleanSubUrl.contains(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                    cleanSubUrl.contains(".ass", ignoreCase = true) ||
                        cleanSubUrl.contains(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
                val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(cleanSubUrl))
                    .setMimeType(mimeType)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                mediaItemBuilder.setSubtitleConfigurations(listOf(subConfig))
            }
            ExoPlayer.Builder(context)
                .setTrackSelector(trackSelector)
                .build()
                .apply {
                    setMediaItem(mediaItemBuilder.build())
                    playWhenReady = true
                    prepare()
                }
        }
    }

    fun applyQualitySelection(option: QualityOption) {
        selectedQuality = option
        if (!isPreviewStream) {
            val builder = trackSelector.buildUponParameters()
            if (option.maxHeight == null) {
                builder.clearVideoSizeConstraints()
            } else {
                builder.setMaxVideoSize(Int.MAX_VALUE, option.maxHeight)
            }
            trackSelector.parameters = builder.build()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer, isPreviewStream, resumePlaybackEnabled) {
        val listener = exoPlayer?.let { player ->
            object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        durationMs = player.duration.coerceAtLeast(0L)
                        playbackError = null
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    val heights = mutableSetOf<Int>()
                    for (group in tracks.groups) {
                        if (group.type == C.TRACK_TYPE_VIDEO) {
                            for (i in 0 until group.length) {
                                val h = group.getTrackFormat(i).height
                                if (h > 0) heights.add(h)
                            }
                        }
                    }
                    if (heights.isNotEmpty()) {
                        val dynamicOptions = listOf(QualityOption(copy.autoQualityLabel, null)) +
                            heights.sortedDescending().map { h -> QualityOption("${h}p", h) }
                        qualityOptions = dynamicOptions
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlayerError(error: PlaybackException) {
                    isBuffering = false
                    playbackError = error.localizedMessage ?: copy.playbackErrorTitle
                }
            }.also { player.addListener(it) }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    if (resumePlaybackEnabled) {
                        onSaveProgress(positionMs, durationMs)
                    }
                    if (isPreviewStream) {
                        isPlaying = false
                    } else {
                        exoPlayer?.pause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            if (resumePlaybackEnabled) {
                onSaveProgress(positionMs, durationMs)
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (exoPlayer != null && listener != null) {
                exoPlayer.removeListener(listener)
                exoPlayer.release()
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            activity?.setSystemBarsVisible(true)
        }
    }

    LaunchedEffect(isFullscreen) {
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        activity?.setSystemBarsVisible(!isFullscreen)
    }

    LaunchedEffect(exoPlayer, isPreviewStream, isPlaying, isSeeking) {
        if (isPreviewStream) {
            while (true) {
                if (isPlaying && !isSeeking) {
                    positionMs = (positionMs + 400L) % PREVIEW_DURATION_MS
                }
                delay(400L)
            }
        } else if (exoPlayer != null) {
            while (true) {
                if (!isSeeking) {
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration
                    if (dur > 0L) durationMs = dur
                }
                delay(400L)
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    val subtitleBadgeLabel = when (subtitleLanguage) {
        SubtitleLanguageOption.AUTO -> copy.subtitleAuto
        SubtitleLanguageOption.OFF -> copy.subtitleOff
        SubtitleLanguageOption.KU -> "KU"
        SubtitleLanguageOption.AR -> "AR"
        SubtitleLanguageOption.EN -> "EN"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KalarBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
            .testTag("video_player_screen")
    ) {
        if (isPreviewStream) {
            PreviewCinemaStage(
                title = title,
                bannerText = "${copy.previewPlayerBanner} • ${selectedQuality.label} • CC: $subtitleBadgeLabel",
                isPlaying = isPlaying
            )
        } else if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view -> view.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isBuffering && playbackError == null && !isPreviewStream) {
            KalarLoadingIndicator(
                showBrandLabel = false,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        playbackError?.let { err ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(copy.playbackErrorTitle, style = MaterialTheme.typography.titleLarge, color = colors.gold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(err, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB4B9C6))
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        playbackError = null
                        isBuffering = true
                        exoPlayer?.prepare()
                        exoPlayer?.play()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text(copy.retry, color = KalarWhite)
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                KalarBlack.copy(alpha = 0.72f),
                                Color.Transparent,
                                KalarBlack.copy(alpha = 0.85f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (isFullscreen) isFullscreen = false else onBack()
                        },
                        modifier = Modifier.size(48.dp).testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = KalarWhite
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = KalarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Active Subtitle Indicator
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xCC1E1821),
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ClosedCaption,
                                contentDescription = copy.subtitleLanguageTitle,
                                tint = colors.gold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = subtitleBadgeLabel,
                                color = KalarWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Video Quality Selector Pill
                    Box {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xCC1E1821),
                            border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { qualityMenuExpanded = true }
                                .testTag("player_quality_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.HighQuality,
                                    contentDescription = copy.videoQualityLabel,
                                    tint = colors.gold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = selectedQuality.label,
                                    color = KalarWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = qualityMenuExpanded,
                            onDismissRequest = { qualityMenuExpanded = false },
                            modifier = Modifier.background(colors.cardSurface)
                        ) {
                            qualityOptions.forEach { option ->
                                val isSelected = option.label == selectedQuality.label
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            color = if (isSelected) colors.accent else colors.textPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        applyQualitySelection(option)
                                        qualityMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = { isFullscreen = !isFullscreen },
                        modifier = Modifier.size(48.dp).testTag("player_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = stringResource(R.string.cd_fullscreen),
                            tint = colors.gold
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isPreviewStream) {
                                    positionMs = (positionMs - 10_000L).coerceAtLeast(0L)
                                } else {
                                    exoPlayer?.let { p ->
                                        p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(KalarBlack.copy(alpha = 0.5f))
                                .testTag("player_rewind_button")
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10s", tint = KalarWhite, modifier = Modifier.size(30.dp))
                        }

                        IconButton(
                            onClick = {
                                if (isPreviewStream) {
                                    isPlaying = !isPlaying
                                } else {
                                    exoPlayer?.let { p ->
                                        if (p.isPlaying) p.pause() else p.play()
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(16.dp, CircleShape, ambientColor = colors.accentGlow)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .border(1.2.dp, colors.gold, CircleShape)
                                .testTag("player_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = KalarWhite,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (isPreviewStream) {
                                    positionMs = (positionMs + 10_000L).coerceAtMost(PREVIEW_DURATION_MS)
                                } else {
                                    exoPlayer?.let { p ->
                                        val maxPos = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                                        p.seekTo((p.currentPosition + 10_000L).coerceAtMost(maxPos))
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(KalarBlack.copy(alpha = 0.5f))
                                .testTag("player_forward_button")
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Forward 10s", tint = KalarWhite, modifier = Modifier.size(30.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
                        Slider(
                            value = positionMs.toFloat().coerceIn(0f, safeDuration),
                            onValueChange = { value ->
                                isSeeking = true
                                positionMs = value.toLong()
                            },
                            onValueChangeFinished = {
                                if (!isPreviewStream) {
                                    exoPlayer?.seekTo(positionMs)
                                }
                                isSeeking = false
                            },
                            valueRange = 0f..safeDuration,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.gold,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = Color(0x44FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("player_seek_bar")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDuration(positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = KalarWhite,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFB4B9C6)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewCinemaStage(
    title: String,
    bannerText: String,
    isPlaying: Boolean
) {
    val colors = KalarTheme.colors
    val anim = rememberInfiniteTransition(label = "preview_player_anim")
    val pulse by anim.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val scaleVal = if (isPlaying) pulse else 1f

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_cinema_theater_bg_1796027359071),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x33D9B675), KalarBlack.copy(alpha = 0.88f))
                    )
                )
        )
        MovingCinemaLightOverlay(intensity = if (isPlaying) 1.05f else 0.45f)

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .graphicsLayer {
                        scaleX = scaleVal
                        scaleY = scaleVal
                    }
                    .shadow(22.dp, CircleShape, ambientColor = colors.accentGlow, spotColor = colors.gold)
                    .clip(CircleShape)
                    .border(2.dp, colors.gold, CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "KALAR FLIX",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.gold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = KalarBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = bannerText,
                    color = Color(0xFFB4B9C6),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Activity.setSystemBarsVisible(visible: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (visible) {
        controller.show(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
