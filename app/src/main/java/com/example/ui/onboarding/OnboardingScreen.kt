package com.example.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Elderly
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.BrowserSound
import com.example.core.audio.BrowserSoundEngine
import com.example.core.audio.VoiceGuideManager
import com.example.core.config.BrowserConfig
import com.example.core.config.HomeUiStyle
import com.example.core.config.SoundPack
import com.example.core.config.ThemePreset
import com.example.core.config.UserProfileMode
import com.example.data.local.entity.SearchEngineEntity
import com.example.ui.components.BrandEmblem
import com.example.ui.components.HomeStylePresetCard
import com.example.ui.components.InteractiveHomeMiniPreview
import com.example.ui.components.ThemePaletteCard
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes
import kotlinx.coroutines.delay

private data class TutorialStop(
    val id: String,
    val title: String,
    val description: String,
    val spoken: String,
    val demoGhost: Boolean = false,
    val demoStealth: Boolean = false,
    val demoSearchText: String = ""
)

private val TUTORIAL_STOPS = listOf(
    TutorialStop(
        id = "normal",
        title = "Top-Left: Normal Mode",
        description = "Your everyday fast browser. Sign in once on YouTube, Google, or GitHub and stay signed in across every search engine switch.",
        spoken = "Top left is Normal Mode. Your logins stay synced across every search engine."
    ),
    TutorialStop(
        id = "ghost",
        title = "Top-Right: Ghost Mode",
        description = "Zero-Trace private mode. Blocks JS cookies, storage, indexedDB, beacons, WebRTC, GPS, USB/Bluetooth & screenshots. Never saves history.",
        spoken = "Top right is Ghost Mode. History, cookies, storage, and tracking APIs are blocked.",
        demoGhost = true
    ),
    TutorialStop(
        id = "search",
        title = "Center Search & Voice Bar",
        description = "Tap to search, use !bangs, paste links instantly, share via QR, toggle AI search, or speak hands-free with Voice Search.",
        spoken = "Use the center pill bar to search, ask with voice, paste links, or share with a Q R code.",
        demoSearchText = "quantum physics explained"
    ),
    TutorialStop(
        id = "stealth",
        title = "Stealth Onion Shield",
        description = "One tap masks your WebRTC IP, timezone, hardware specs, and User-Agent — and routes through a local SOCKS5 proxy when available.",
        spoken = "Tap Stealth to hide your device fingerprint and optionally route through a local onion proxy.",
        demoStealth = true
    ),
    TutorialStop(
        id = "engines",
        title = "23+ Search Engine Carousel",
        description = "Slide to switch instantly between DuckDuckGo, Google, Startpage, Perplexity, Bing, YouTube, Wikipedia & more without losing logins.",
        spoken = "Swipe the engine row to switch search engines anytime without signing in again."
    ),
    TutorialStop(
        id = "dock",
        title = "Bottom Floating Dock & Burn",
        description = "Navigate Back/Forward, tap Center for Home/Search, swipe up on Tab Counter, tap Burn to wipe session data, or open Menu for Settings & MCP.",
        spoken = "The bottom dock gives quick access to back, forward, tabs, shields, burn data, and settings."
    )
)

/**
 * First-launch-only cinematic 4-stage onboarding:
 * 0: Animated Intro Loader + synthesized startup chime
 * 1: UI Design Style & Color Palette Picker (live preview)
 * 2: Interactive Live Button-by-Button Tutorial (optional Auto-Demo + optional TTS Voice Guide OFF by default)
 * 3: Full Search Engine Picker (Normal & Ghost defaults)
 */
@Composable
fun OnboardingScreen(
    searchEngines: List<SearchEngineEntity>,
    initialStyle: HomeUiStyle,
    initialTheme: ThemePreset,
    initialSoundEnabled: Boolean,
    initialTtsEnabled: Boolean,
    initialProfile: UserProfileMode = UserProfileMode.DEFAULT,
    voiceGuide: VoiceGuideManager,
    onPreviewStyle: (HomeUiStyle) -> Unit,
    onPreviewTheme: (ThemePreset) -> Unit,
    onPreviewProfile: (UserProfileMode) -> Unit = {},
    onComplete: (Long, Long?, HomeUiStyle, ThemePreset, Boolean, Boolean, UserProfileMode) -> Unit
) {
    val tokens = LocalAetherTokens.current
    var step by remember { mutableIntStateOf(0) }
    var chosenStyle by remember { mutableStateOf(initialStyle) }
    var chosenTheme by remember { mutableStateOf(initialTheme) }
    var chosenProfile by remember { mutableStateOf(initialProfile) }
    var soundEnabled by remember { mutableStateOf(initialSoundEnabled) }
    var ttsEnabled by remember { mutableStateOf(initialTtsEnabled) }

    var tutorialIndex by remember { mutableIntStateOf(0) }
    var autoDemo by remember { mutableStateOf(false) }

    var filterQuery by remember { mutableStateOf("") }
    var selectedNormalId by remember(searchEngines) {
        mutableLongStateOf(
            searchEngines.firstOrNull { it.isDefaultNormal }?.id
                ?: searchEngines.firstOrNull { it.shortcutKeyword == "ddg" }?.id
                ?: searchEngines.firstOrNull()?.id ?: 1L
        )
    }
    var selectedGhostId by remember(searchEngines) {
        mutableLongStateOf(
            searchEngines.firstOrNull { it.isDefaultGhost }?.id
                ?: searchEngines.firstOrNull { it.shortcutKeyword == "ddg" }?.id ?: selectedNormalId
        )
    }
    var pickingGhost by remember { mutableStateOf(false) }

    fun playFx(sound: BrowserSound) {
        BrowserSoundEngine.play(sound, SoundPack.CRYSTAL, enabled = soundEnabled, volume = 0.55f)
    }

    fun speakStep(text: String) {
        if (ttsEnabled) {
            voiceGuide.setEnabled(true)
            voiceGuide.speak(text)
        }
    }

    // Auto-play startup chime & progress loader in Stage 0
    var bootProgress by remember { mutableFloatStateOf(0f) }
    var bootLabel by remember { mutableStateOf("Initializing Ayush Khoj…") }
    LaunchedEffect(step) {
        if (step == 0) {
            playFx(BrowserSound.INTRO_CHIME)
            bootProgress = 0.08f
            bootLabel = "Initializing Privacy Shield…"
            delay(650L)
            bootProgress = 0.42f
            bootLabel = "Preparing Zero-Trace Ghost Engine…"
            delay(650L)
            bootProgress = 0.78f
            bootLabel = "Loading 23+ Search Engines…"
            delay(650L)
            bootProgress = 1f
            bootLabel = "Ready!"
            delay(420L)
            if (step == 0) {
                step = 1
                speakStep("Welcome to Ayush Khoj. Choose your preferred home design style and color theme.")
            }
        } else if (step == 2) {
            playFx(BrowserSound.TUTORIAL_STEP)
            speakStep(TUTORIAL_STOPS[tutorialIndex].spoken)
        } else if (step == 3) {
            speakStep("Now pick your default search engines for Normal and Ghost mode.")
        }
    }

    LaunchedEffect(tutorialIndex, step, autoDemo) {
        if (step == 2) {
            playFx(BrowserSound.TUTORIAL_STEP)
            speakStep(TUTORIAL_STOPS[tutorialIndex].spoken)
            if (autoDemo) {
                delay(3200L)
                if (tutorialIndex < TUTORIAL_STOPS.lastIndex) {
                    tutorialIndex++
                } else {
                    autoDemo = false
                }
            }
        }
    }

    val filteredEngines = remember(searchEngines, filterQuery) {
        if (filterQuery.isBlank()) searchEngines
        else searchEngines.filter {
            it.name.contains(filterQuery, true) || it.bangCommand.contains(filterQuery, true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Sound, TTS (OFF by default), and Skip button
            if (step > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                soundEnabled = !soundEnabled
                                if (soundEnabled) BrowserSoundEngine.play(BrowserSound.TOGGLE_ON, SoundPack.CRYSTAL, true, 0.55f)
                            },
                            modifier = Modifier.testTag("onboarding_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                                contentDescription = "Toggle Sound Effects",
                                tint = if (soundEnabled) tokens.primaryAccent else tokens.textTertiary
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    ttsEnabled = !ttsEnabled
                                    voiceGuide.setEnabled(ttsEnabled)
                                    playFx(if (ttsEnabled) BrowserSound.TOGGLE_ON else BrowserSound.TOGGLE_OFF)
                                    if (ttsEnabled) voiceGuide.speak("Voice guide is now enabled.")
                                }
                                .testTag("onboarding_tts_toggle"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (ttsEnabled) tokens.primaryAccent.copy(alpha = 0.18f) else tokens.surface,
                            border = BorderStroke(0.7.dp, if (ttsEnabled) tokens.primaryAccent else tokens.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (ttsEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = "Toggle Voice Guide",
                                    tint = if (ttsEnabled) tokens.primaryAccent else tokens.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (ttsEnabled) "TTS ON" else "TTS OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (ttsEnabled) tokens.primaryAccent else tokens.textSecondary
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            playFx(BrowserSound.TAP)
                            voiceGuide.stop()
                            onComplete(selectedNormalId, selectedGhostId, chosenStyle, chosenTheme, soundEnabled, ttsEnabled, chosenProfile)
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Skip", color = tokens.textSecondary)
                    }
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    fadeIn(spring(dampingRatio = Spring.DampingRatioNoBouncy)) togetherWith fadeOut()
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_stage"
            ) { stage ->
                when (stage) {
                    0 -> IntroLoaderStage(
                        progress = bootProgress,
                        statusLabel = bootLabel,
                        soundEnabled = soundEnabled,
                        onToggleSound = { soundEnabled = !soundEnabled },
                        onTapContinue = {
                            playFx(BrowserSound.TAP)
                            step = 1
                        }
                    )
                    1 -> StyleAndThemePickerStage(
                        chosenProfile = chosenProfile,
                        chosenStyle = chosenStyle,
                        chosenTheme = chosenTheme,
                        onSelectProfile = {
                            chosenProfile = it
                            onPreviewProfile(it)
                            playFx(BrowserSound.TOGGLE_ON)
                        },
                        onSelectStyle = {
                            chosenStyle = it
                            onPreviewStyle(it)
                            playFx(BrowserSound.TOGGLE_ON)
                        },
                        onSelectTheme = {
                            chosenTheme = it
                            onPreviewTheme(it)
                            playFx(BrowserSound.TAP)
                        },
                        onNext = {
                            playFx(BrowserSound.TUTORIAL_STEP)
                            tutorialIndex = 0
                            step = 2
                        }
                    )
                    2 -> InteractiveTourStage(
                        currentIndex = tutorialIndex,
                        autoDemo = autoDemo,
                        ttsEnabled = ttsEnabled,
                        onToggleAuto = {
                            autoDemo = !autoDemo
                            playFx(BrowserSound.TOGGLE_ON)
                        },
                        onToggleTts = {
                            ttsEnabled = !ttsEnabled
                            voiceGuide.setEnabled(ttsEnabled)
                            if (ttsEnabled) voiceGuide.speak(TUTORIAL_STOPS[tutorialIndex].spoken)
                        },
                        onSelectIndex = { tutorialIndex = it },
                        onPrev = {
                            if (tutorialIndex > 0) tutorialIndex-- else step = 1
                        },
                        onNext = {
                            if (tutorialIndex < TUTORIAL_STOPS.lastIndex) tutorialIndex++ else step = 3
                        }
                    )
                    else -> EngineSelectionStage(
                        searchEngines = filteredEngines,
                        totalCount = searchEngines.size,
                        filterQuery = filterQuery,
                        onFilterChange = { filterQuery = it },
                        pickingGhost = pickingGhost,
                        onTogglePickingGhost = {
                            pickingGhost = it
                            playFx(if (it) BrowserSound.MODE_GHOST else BrowserSound.MODE_NORMAL)
                        },
                        selectedNormalId = selectedNormalId,
                        selectedGhostId = selectedGhostId,
                        onPickEngine = { id ->
                            playFx(BrowserSound.TAP)
                            if (pickingGhost) selectedGhostId = id else selectedNormalId = id
                        },
                        onBack = { step = 2 },
                        onFinish = {
                            voiceGuide.stop()
                            onComplete(selectedNormalId, selectedGhostId, chosenStyle, chosenTheme, soundEnabled, ttsEnabled, chosenProfile)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroLoaderStage(
    progress: Float,
    statusLabel: String,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onTapContinue: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val animProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "boot_arc"
    )
    val inf = rememberInfiniteTransition(label = "intro_pulse")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "orbit_spin"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "emblem_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTapContinue)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(164.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = tokens.hairlineBorder,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(tokens.primaryAccent, tokens.secondaryAccent, tokens.primaryAccent)
                    ),
                    startAngle = spin - 90f,
                    sweepAngle = (animProgress * 360f).coerceAtLeast(24f),
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Box(modifier = Modifier.scale(pulse)) {
                BrandEmblem(size = 96.dp)
            }
        }
        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = BrowserConfig.APP_DISPLAY_NAME.uppercase(),
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp),
            color = tokens.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
        Spacer(modifier = Modifier.height(22.dp))
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onToggleSound),
            shape = RoundedCornerShape(999.dp),
            color = tokens.surface,
            border = BorderStroke(0.7.dp, tokens.hairlineBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                    contentDescription = null,
                    tint = tokens.primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (soundEnabled) "Intro Sound ON" else "Intro Sound OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text("Tap anywhere to continue", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
    }
}

@Composable
private fun StyleAndThemePickerStage(
    chosenProfile: UserProfileMode,
    chosenStyle: HomeUiStyle,
    chosenTheme: ThemePreset,
    onSelectProfile: (UserProfileMode) -> Unit,
    onSelectStyle: (HomeUiStyle) -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val buttonContainer = Color(chosenTheme.previewAccentHex)
    val buttonContent = LuxuryPalettes.accessibleOnColor(buttonContainer)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Choose Your Mode",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.textPrimary
        )
        Text(
            text = "Pick who is using this browser. Default has no restrictions, Minor locks 18+ Protection ON, Adult lets you toggle freely, and Old / Senior makes text big and clear.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )

        UserProfileMode.selectableModes.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { mode ->
                    ProfileModeOnboardingCard(
                        mode = mode,
                        selected = (mode == chosenProfile) || (mode == UserProfileMode.SENIOR && chosenProfile.isSeniorLike) || (mode == UserProfileMode.MINOR && chosenProfile.isMinorLocked),
                        onClick = { onSelectProfile(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pick Your Style",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.textPrimary
        )
        Text(
            text = "Tap any layout or color palette to preview it live. Everything updates globally without restarting.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )

        // Interactive real-time mini browser preview
        InteractiveHomeMiniPreview(
            homeStyle = chosenStyle,
            themePreset = chosenTheme
        )

        Text(
            text = "Home Layout Style (${HomeUiStyle.entries.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary
        )

        // Balanced 2×4 grid of all 8 Home Layout Style Presets
        HomeUiStyle.entries.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { style ->
                    HomeStylePresetCard(
                        style = style,
                        selected = style == chosenStyle,
                        onClick = { onSelectStyle(style) },
                        modifier = Modifier.weight(1f),
                        testTag = "onboard_style_${style.id}"
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Color Palette (${ThemePreset.entries.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary
        )

        // Balanced 2×10 grid of all 20 curated Dark-Fused & Light palettes
        ThemePreset.entries.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { preset ->
                    ThemePaletteCard(
                        preset = preset,
                        selected = preset == chosenTheme,
                        onClick = { onSelectTheme(preset) },
                        modifier = Modifier.weight(1f),
                        testTag = "onboard_theme_${preset.id}"
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("onboarding_to_tour_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonContainer,
                contentColor = buttonContent
            )
        ) {
            Text(
                text = "Start Interactive Tour",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = buttonContent
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = buttonContent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun InteractiveTourStage(
    currentIndex: Int,
    autoDemo: Boolean,
    ttsEnabled: Boolean,
    onToggleAuto: () -> Unit,
    onToggleTts: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val stop = TUTORIAL_STOPS[currentIndex]
    val inf = rememberInfiniteTransition(label = "spot_pulse")
    val spotScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "spot_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Button Tour (${currentIndex + 1}/${TUTORIAL_STOPS.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onToggleAuto),
                    shape = RoundedCornerShape(999.dp),
                    color = if (autoDemo) tokens.primaryAccent.copy(alpha = 0.20f) else tokens.surface,
                    border = BorderStroke(0.7.dp, if (autoDemo) tokens.primaryAccent else tokens.hairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.PlayArrow, null, tint = if (autoDemo) tokens.primaryAccent else tokens.textSecondary, modifier = Modifier.size(14.dp))
                        Text(if (autoDemo) "Auto ON" else "Auto Play", style = MaterialTheme.typography.labelSmall, color = if (autoDemo) tokens.primaryAccent else tokens.textSecondary)
                    }
                }
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onToggleTts),
                    shape = RoundedCornerShape(999.dp),
                    color = if (ttsEnabled) tokens.primaryAccent.copy(alpha = 0.20f) else tokens.surface,
                    border = BorderStroke(0.7.dp, if (ttsEnabled) tokens.primaryAccent else tokens.hairlineBorder)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.RecordVoiceOver, null, tint = if (ttsEnabled) tokens.primaryAccent else tokens.textSecondary, modifier = Modifier.size(14.dp))
                        Text("Voice", style = MaterialTheme.typography.labelSmall, color = if (ttsEnabled) tokens.primaryAccent else tokens.textSecondary)
                    }
                }
            }
        }

        // Animated Live Interactive Browser Mockup
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = if (stop.demoGhost) Color(0xFF0A080C) else tokens.surface,
            border = BorderStroke(1.2.dp, if (stop.demoGhost) tokens.burnEmber else tokens.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Mockup Top Corners
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MockSpotPill(
                        label = "Normal",
                        icon = Icons.Outlined.VerifiedUser,
                        highlighted = stop.id == "normal",
                        accent = tokens.primaryAccent,
                        spotScale = spotScale,
                        onClick = { onSelectIndex(0) }
                    )
                    MockSpotPill(
                        label = "Ghost",
                        icon = Icons.Outlined.VisibilityOff,
                        highlighted = stop.id == "ghost",
                        accent = tokens.burnEmber,
                        spotScale = spotScale,
                        onClick = { onSelectIndex(1) }
                    )
                }

                // Mockup Stealth chip
                MockSpotPill(
                    label = if (stop.demoStealth) "Stealth ON" else "Stealth",
                    icon = Icons.Outlined.VpnKey,
                    highlighted = stop.id == "stealth",
                    accent = tokens.statusSafe,
                    spotScale = spotScale,
                    onClick = { onSelectIndex(3) }
                )

                // Mockup Center Search Bar
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BrandEmblem(size = 52.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(if (stop.id == "search") spotScale else 1f)
                            .clickable { onSelectIndex(2) },
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.elevatedSurface,
                        border = BorderStroke(
                            width = if (stop.id == "search") 2.dp else 0.7.dp,
                            color = if (stop.id == "search") tokens.primaryAccent else tokens.hairlineBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Search, null, tint = tokens.primaryAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = stop.demoSearchText.ifBlank { "Search or type URL…" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (stop.demoSearchText.isNotBlank()) tokens.textPrimary else tokens.textTertiary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Outlined.Bolt, null, tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                            Icon(Icons.Outlined.Mic, null, tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Mockup Engine row
                    Row(
                        modifier = Modifier
                            .scale(if (stop.id == "engines") spotScale else 1f)
                            .clickable { onSelectIndex(4) },
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("DuckDuckGo", "Google", "Startpage").forEachIndexed { idx, name ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (idx == 0) tokens.primaryAccent else tokens.elevatedSurface,
                                border = BorderStroke(
                                    if (stop.id == "engines") 1.5.dp else 0.5.dp,
                                    if (stop.id == "engines") tokens.primaryAccent else tokens.hairlineBorder
                                )
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == 0) tokens.onPrimaryAccent else tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Mockup Floating Bottom Dock
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(if (stop.id == "dock") spotScale else 1f)
                        .clickable { onSelectIndex(5) },
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.elevatedSurface,
                    border = BorderStroke(if (stop.id == "dock") 2.dp else 0.7.dp, if (stop.id == "dock") tokens.primaryAccent else tokens.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        Icon(Icons.Outlined.Search, null, tint = tokens.primaryAccent, modifier = Modifier.size(20.dp))
                        Icon(Icons.Outlined.Shield, null, tint = tokens.statusSafe, modifier = Modifier.size(18.dp))
                        Icon(Icons.Outlined.LocalFireDepartment, null, tint = tokens.burnEmber, modifier = Modifier.size(18.dp))
                        Icon(Icons.Outlined.Menu, null, tint = tokens.textPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Current stop explanation card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = tokens.surface,
            border = BorderStroke(0.8.dp, tokens.primaryAccent.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stop.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.primaryAccent)
                Text(stop.description, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            }
        }

        // Stepper dots
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TUTORIAL_STOPS.indices.forEach { idx ->
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (idx == currentIndex) 22.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (idx == currentIndex) tokens.primaryAccent else tokens.hairlineBorder)
                        .clickable { onSelectIndex(idx) }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onPrev, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Back")
            }
            Button(
                onClick = onNext,
                modifier = Modifier.weight(1.4f).height(50.dp).testTag("onboarding_tour_next"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
            ) {
                Text(if (currentIndex == TUTORIAL_STOPS.lastIndex) "Choose Search Engine" else "Next Tip", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MockSpotPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    accent: Color,
    spotScale: Float,
    onClick: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = Modifier
            .scale(if (highlighted) spotScale else 1f)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) accent.copy(alpha = 0.22f) else tokens.elevatedSurface,
        border = BorderStroke(if (highlighted) 2.dp else 0.7.dp, if (highlighted) accent else tokens.hairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = if (highlighted) accent else tokens.textSecondary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (highlighted) accent else tokens.textSecondary)
        }
    }
}

@Composable
private fun EngineSelectionStage(
    searchEngines: List<SearchEngineEntity>,
    totalCount: Int,
    filterQuery: String,
    onFilterChange: (String) -> Unit,
    pickingGhost: Boolean,
    onTogglePickingGhost: (Boolean) -> Unit,
    selectedNormalId: Long,
    selectedGhostId: Long,
    onPickEngine: (Long) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text("Select Search Engine", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Choose defaults for Normal & Ghost mode. Logins stay synced when switching engines in Normal mode.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("Normal Default", !pickingGhost, { onTogglePickingGhost(false) }, Modifier.weight(1f))
            ModeChip("Ghost Default", pickingGhost, { onTogglePickingGhost(true) }, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = filterQuery,
            onValueChange = onFilterChange,
            placeholder = { Text("Filter $totalCount search engines…", color = tokens.textTertiary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = tokens.textSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.primaryAccent,
                unfocusedBorderColor = tokens.hairlineBorder,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedContainerColor = tokens.surface,
                unfocusedContainerColor = tokens.surface
            )
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(searchEngines, key = { it.id }) { engine ->
                val isSelected = if (pickingGhost) selectedGhostId == engine.id else selectedNormalId == engine.id
                val badgeColor = LuxuryPalettes.parseHex(engine.accentHex, tokens.primaryAccent)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPickEngine(engine.id) }
                        .testTag("onboard_engine_${engine.shortcutKeyword}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) tokens.primaryAccent.copy(alpha = 0.14f) else tokens.surface,
                    border = BorderStroke(if (isSelected) 1.5.dp else 0.6.dp, if (isSelected) tokens.primaryAccent else tokens.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(badgeColor.copy(alpha = 0.16f))
                                .border(0.5.dp, badgeColor.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(engine.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = badgeColor)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(engine.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                            Text("Bang shortcut: ${engine.bangCommand}", style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
                        }
                        if (isSelected) Icon(Icons.Rounded.CheckCircle, "Selected", tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(16.dp)) {
                Text("Tour")
            }
            Button(
                onClick = onFinish,
                modifier = Modifier.weight(2f).height(54.dp).testTag("onboarding_finish_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
            ) {
                Text("Start Browsing", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun ProfileModeOnboardingCard(
    mode: UserProfileMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAetherTokens.current
    val (title, subtitle, badgeIcon, accent) = when (mode) {
        UserProfileMode.MINOR, UserProfileMode.STUDENT -> QuadProfile(
            "Minor",
            "18+ Protection locked ON",
            Icons.Outlined.ChildCare,
            tokens.statusSafe
        )
        UserProfileMode.ADULT -> QuadProfile(
            "Adult",
            "18+ filter optional",
            Icons.Outlined.Person,
            tokens.primaryAccent
        )
        UserProfileMode.SENIOR, UserProfileMode.OLDER -> QuadProfile(
            "Old / Senior",
            "Big fonts & clear UI",
            Icons.Outlined.Elderly,
            Color(0xFFF59E0B)
        )
        UserProfileMode.DEFAULT -> QuadProfile(
            "Default",
            "Full control · 18+ OFF",
            Icons.Outlined.Tune,
            tokens.secondaryAccent
        )
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("onboard_profile_${mode.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else tokens.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 0.8.dp,
            color = if (selected) accent else tokens.hairlineBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(badgeIcon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
                }
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
    }
}

private data class QuadProfile(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color
)

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalAetherTokens.current
    Surface(
        modifier = modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) tokens.primaryAccent else tokens.surface,
        border = BorderStroke(0.7.dp, if (selected) tokens.primaryAccent else tokens.hairlineBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) tokens.onPrimaryAccent else tokens.textSecondary
            )
        }
    }
}
