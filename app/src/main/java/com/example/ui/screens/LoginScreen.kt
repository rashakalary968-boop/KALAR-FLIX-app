package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.security.TestModeConfig
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.KalarBlack
import com.example.ui.theme.KalarChrome
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite
import com.example.ui.viewmodel.LoginFormState

@Composable
fun LoginScreen(
    language: AppLanguage,
    telegramUrl: String,
    isTestModeAllowed: Boolean,
    formState: LoginFormState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onDismissError: () -> Unit
) {
    val colors = KalarTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val copy = remember(language) { AppStrings.forLanguage(language) }

    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showRequestKeyDialog by remember { mutableStateOf(false) }

    val passwordFocusRequester = remember { FocusRequester() }

    val anim = rememberInfiniteTransition(label = "native_login_anim")
    val floatY by anim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val glowPulse by anim.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("login_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cinema_theater_bg_1796027359071),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (colors.isDark) 1f else 0.22f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (colors.isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.65f),
                                colors.accentDeep.copy(alpha = 0.26f),
                                colors.background.copy(alpha = 0.90f),
                                colors.background
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.78f),
                                colors.background.copy(alpha = 0.88f),
                                colors.background.copy(alpha = 0.96f),
                                colors.background
                            )
                        )
                    }
                )
        )

        MovingCinemaLightOverlay(intensity = 1f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (colors.isDark) Color(0xCC161316) else colors.surface.copy(alpha = 0.95f),
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(colors.gold.copy(alpha = 0.6f), colors.accent.copy(alpha = 0.6f))
                            )
                        ),
                        modifier = Modifier.shadow(10.dp, RoundedCornerShape(99.dp), ambientColor = colors.gold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LanguagePillOption(
                                label = "عربي",
                                selected = language == AppLanguage.AR,
                                tag = "lang_ar"
                            ) { onSelectLanguage(AppLanguage.AR) }

                            Text("|", color = colors.borderSubtle, fontSize = 12.sp)

                            LanguagePillOption(
                                label = "EN",
                                selected = language == AppLanguage.EN,
                                tag = "lang_en"
                            ) { onSelectLanguage(AppLanguage.EN) }

                            Text("|", color = colors.borderSubtle, fontSize = 12.sp)

                            LanguagePillOption(
                                label = "کوردی",
                                selected = language == AppLanguage.KU,
                                tag = "lang_ku"
                            ) { onSelectLanguage(AppLanguage.KU) }
                        }
                    }

                    Text(
                        text = "KALAR FLIX • v9.0",
                        color = if (colors.isDark) colors.gold.copy(alpha = 0.9f) else colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { translationY = floatY }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(118.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = CircleShape,
                            ambientColor = colors.accentGlow,
                            spotColor = colors.gold
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    colors.accentGlow.copy(alpha = 0.45f * glowPulse),
                                    if (colors.isDark) Color(0xFF1A0709) else colors.surface,
                                    colors.background
                                )
                            )
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    colors.gold.copy(alpha = 0.95f),
                                    colors.accentGlow.copy(alpha = 0.9f),
                                    colors.gold.copy(alpha = 0.75f)
                                )
                            ),
                            shape = CircleShape
                        )
                        .padding(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "KALAR",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 31.sp,
                    letterSpacing = 4.sp,
                    color = if (colors.isDark) KalarChrome else KalarBlack
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.gold)))
                    )
                    Text(
                        text = "FLIX",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 5.sp,
                        color = colors.accent
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.5.dp)
                            .background(Brush.horizontalGradient(listOf(colors.gold, Color.Transparent)))
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(
                        width = 1.3.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                colors.gold.copy(alpha = 0.75f),
                                colors.accent.copy(alpha = 0.55f),
                                colors.borderSubtle
                            )
                        )
                    ),
                    modifier = Modifier
                        .padding(top = 28.dp)
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (colors.isDark) 26.dp else 18.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = if (colors.isDark) colors.accent else Color(0x33111318),
                            spotColor = colors.accentGlow
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(colors.cardTop, colors.cardSurface, colors.cardBottom)
                                )
                            )
                            .drawBehind {
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.7f),
                                            colors.gold.copy(alpha = 0.25f),
                                            Color.Transparent
                                        )
                                    ),
                                    start = Offset(24f, 2f),
                                    end = Offset(size.width - 24f, 2f),
                                    strokeWidth = 2f
                                )
                            }
                            .padding(start = 20.dp, end = 20.dp, top = 38.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = glowPulse))
                                )
                                Text(
                                    text = copy.signInHeader,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = "KALAR FLIX",
                                color = if (colors.isDark) colors.gold.copy(alpha = 0.85f) else colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        CinemaInputField(
                            value = username,
                            onValueChange = { username = it },
                            placeholder = copy.usernamePlaceholder,
                            borderBrush = Brush.horizontalGradient(
                                listOf(colors.gold.copy(alpha = 0.78f), colors.borderSubtle, colors.gold.copy(alpha = 0.78f))
                            ),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = if (colors.isDark) colors.gold else colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = {
                                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                        if (pasted.isNotEmpty()) {
                                            username = pasted
                                            Toast.makeText(context, copy.pastedFromClipboard, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(36.dp).testTag("paste_username_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = stringResource(R.string.cd_paste_username),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Next,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { passwordFocusRequester.requestFocus() }
                            ),
                            modifier = Modifier.testTag("username_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        CinemaInputField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = copy.passwordPlaceholder,
                            borderBrush = Brush.horizontalGradient(
                                listOf(colors.accent.copy(alpha = 0.75f), colors.gold.copy(alpha = 0.55f), colors.accent.copy(alpha = 0.75f))
                            ),
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (colors.isDark) colors.gold else colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(36.dp).testTag("toggle_password_button")
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = stringResource(R.string.cd_toggle_password),
                                        tint = if (passwordVisible) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                                autoCorrectEnabled = false
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboard?.hide()
                                    onLogin(username, password)
                                }
                            ),
                            inputModifier = Modifier.focusRequester(passwordFocusRequester),
                            modifier = Modifier.testTag("password_input")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Cinematic3DButton(
                            onClick = {
                                keyboard?.hide()
                                onLogin(username, password)
                            },
                            height = 54.dp,
                            shape = RoundedCornerShape(16.dp),
                            enabled = !formState.isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_button")
                        ) {
                            if (formState.isLoading) {
                                CircularProgressIndicator(
                                    color = KalarWhite,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                Text(
                                    text = copy.loginButton,
                                    color = KalarWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showRequestKeyDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("request_key_button")
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.borderSubtle)
                            Text(
                                text = copy.dontHaveKey,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = colors.borderSubtle)
                        }

                        if (isTestModeAllowed) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (colors.isDark) Color(0xFF1B1215) else colors.cardElevated,
                                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("test_mode_panel")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = copy.testModeSectionTitle,
                                        color = if (colors.isDark) colors.gold else colors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = copy.testModeInternalNote,
                                        color = colors.textMuted,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Cinematic3DButton(
                                        onClick = {
                                            username = TestModeConfig.INTERNAL_TEST_USERNAME
                                            password = TestModeConfig.INTERNAL_TEST_KEY
                                            onLogin(
                                                TestModeConfig.INTERNAL_TEST_USERNAME,
                                                TestModeConfig.INTERNAL_TEST_KEY
                                            )
                                        },
                                        height = 38.dp,
                                        shape = RoundedCornerShape(99.dp),
                                        modifier = Modifier.testTag("test_preview_pill")
                                    ) {
                                        Text(
                                            text = copy.fillTestCode,
                                            color = KalarWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(18.dp, CircleShape, ambientColor = colors.gold, spotColor = colors.accentGlow)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(colors.accentDeep, if (colors.isDark) Color(0xFF191214) else Color(0xFF281014))
                            )
                        )
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(listOf(colors.gold, colors.accentGlow)),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF229ED9),
                border = BorderStroke(1.dp, Color(0x88FFFFFF)),
                modifier = Modifier
                    .size(52.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp), ambientColor = Color(0xFF229ED9))
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (telegramUrl.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl)))
                            }.onFailure {
                                Toast.makeText(context, telegramUrl, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            showRequestKeyDialog = true
                        }
                    }
                    .testTag("telegram_button")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF45BFFA), Color(0xFF1982B8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Telegram",
                        tint = Color.White,
                        modifier = Modifier
                            .size(24.dp)
                            .offset(x = (-1).dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = copy.appVersionText,
                color = colors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (formState.errorMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissError,
            containerColor = colors.cardSurface,
            titleContentColor = if (colors.isDark) colors.gold else colors.accent,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = formState.errorTitle ?: copy.loginFailedTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formState.errorMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                    if (formState.needsServerConfig && isTestModeAllowed) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardElevated,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = copy.testModeHint,
                                color = if (colors.isDark) colors.gold else colors.accent,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (formState.needsServerConfig && isTestModeAllowed) {
                    Cinematic3DButton(
                        onClick = {
                            onDismissError()
                            username = TestModeConfig.INTERNAL_TEST_USERNAME
                            password = TestModeConfig.INTERNAL_TEST_KEY
                            onLogin(
                                TestModeConfig.INTERNAL_TEST_USERNAME,
                                TestModeConfig.INTERNAL_TEST_KEY
                            )
                        },
                        height = 44.dp,
                        modifier = Modifier.testTag("use_test_login_button")
                    ) {
                        Text(copy.fillTestCode, color = KalarWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else {
                    Cinematic3DButton(
                        onClick = onDismissError,
                        height = 42.dp
                    ) {
                        Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (formState.needsServerConfig && isTestModeAllowed) {
                    OutlinedButton(
                        onClick = onDismissError,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                    ) {
                        Text(copy.close, color = if (colors.isDark) colors.gold else colors.accent)
                    }
                }
            }
        )
    }

    if (showRequestKeyDialog) {
        AlertDialog(
            onDismissRequest = { showRequestKeyDialog = false },
            containerColor = colors.cardSurface,
            titleContentColor = if (colors.isDark) colors.gold else colors.accent,
            textContentColor = colors.textSecondary,
            title = { Text(copy.requestKeyTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(copy.requestKeyBody, style = MaterialTheme.typography.bodyMedium)
                    if (isTestModeAllowed) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardElevated,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = copy.testModeHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (colors.isDark) colors.gold else colors.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (isTestModeAllowed) {
                    Cinematic3DButton(
                        onClick = {
                            showRequestKeyDialog = false
                            username = TestModeConfig.INTERNAL_TEST_USERNAME
                            password = TestModeConfig.INTERNAL_TEST_KEY
                            onLogin(
                                TestModeConfig.INTERNAL_TEST_USERNAME,
                                TestModeConfig.INTERNAL_TEST_KEY
                            )
                        },
                        height = 42.dp
                    ) {
                        Text(copy.fillTestCode, color = KalarWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else if (telegramUrl.isNotBlank()) {
                    Cinematic3DButton(
                        onClick = {
                            showRequestKeyDialog = false
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl)))
                            }
                        },
                        height = 42.dp
                    ) {
                        Text(copy.openTelegram, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Cinematic3DButton(
                        onClick = { showRequestKeyDialog = false },
                        height = 42.dp
                    ) {
                        Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRequestKeyDialog = false },
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                ) {
                    Text(copy.close, color = if (colors.isDark) colors.gold else colors.accent)
                }
            }
        )
    }
}

@Composable
private fun LanguagePillOption(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val colors = KalarTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(colors.accentDeep, colors.accent))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) KalarWhite else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CinemaInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    borderBrush: Brush,
    leadingContent: @Composable () -> Unit,
    trailingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = KalarTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardElevated,
        border = BorderStroke(1.2.dp, borderBrush),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = colors.accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (colors.isDark) listOf(Color(0xFF201C23), Color(0xFF141116))
                        else listOf(Color(0xFFFFFFFF), Color(0xFFF0F2F6))
                    )
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingContent()
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textMuted,
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.accent),
                    visualTransformation = visualTransformation,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Start
                    ),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = inputModifier
                        .fillMaxWidth()
                        .then(modifier)
                )
            }
            trailingContent()
        }
    }
}
