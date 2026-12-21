package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.config.AnimationSpeedPreset
import com.example.core.config.BackgroundStyle
import com.example.core.config.BrowserConfig
import com.example.core.config.BrowserFontPreset
import com.example.core.config.ColorSurfaceMode
import com.example.core.config.DesignStylePreset
import com.example.core.config.TabSwitcherStyle
import com.example.core.config.ThemePreset
import com.example.core.config.ToolbarDensity
import com.example.core.config.ToolbarLayoutMode
import com.example.core.config.UiDensityMode
import com.example.core.preferences.PrefKeys
import com.example.ui.browser.BrowserUiState
import com.example.ui.browser.BrowserViewModel
import com.example.ui.components.GlassCard
import com.example.ui.panels.FullPanelScaffold
import com.example.ui.panels.SmallPillChip
import com.example.ui.theme.LocalAetherTokens
import com.example.ui.theme.LuxuryPalettes
import java.io.File

@Composable
fun CustomizationStudioScreen(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalAetherTokens.current
    val prefs = state.preferences

    var hexInput by remember(prefs.accentHex) {
        mutableStateOf(if (prefs.accentHex.equals("auto", true)) LuxuryPalettes.toHex(tokens.primaryAccent) else prefs.accentHex)
    }
    val initialColor = remember(prefs.accentHex, tokens.primaryAccent) {
        if (prefs.accentHex.equals("auto", true)) tokens.primaryAccent
        else LuxuryPalettes.parseHex(prefs.accentHex, tokens.primaryAccent)
    }
    var redChannel by remember(initialColor) { mutableFloatStateOf(initialColor.red) }
    var greenChannel by remember(initialColor) { mutableFloatStateOf(initialColor.green) }
    var blueChannel by remember(initialColor) { mutableFloatStateOf(initialColor.blue) }

    var themeJsonInput by remember { mutableStateOf("") }
    var themeJsonStatus by remember { mutableStateOf("") }

    // Zero-permission Photo Picker for Custom Wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCustomWallpaperFromUri(uri)
        }
    }

    // Zero-permission document picker for custom .ttf / .otf font files
    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCustomFontFromUri(uri)
        }
    }

    FullPanelScaffold(title = "Customization Studio", onClose = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Live Real-Time Design Token Preview Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("studio_live_preview"),
                    backgroundColor = tokens.background
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "LIVE PREVIEW · ${prefs.designStylePreset.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = tokens.textTertiary
                        )
                        Text(
                            text = BrowserConfig.APP_DISPLAY_NAME,
                            style = MaterialTheme.typography.displayMedium,
                            color = tokens.textPrimary
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(tokens.cornerRadiusDp.dp),
                            color = tokens.glassSurface,
                            border = BorderStroke(tokens.borderWidthDp.coerceAtLeast(0.6f).dp, tokens.primaryAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Search ${state.activeSearchEngine.name}…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (prefs.dynamicGradientEnabled) {
                                                Brush.linearGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent))
                                            } else {
                                                Brush.linearGradient(listOf(tokens.primaryAccent, tokens.primaryAccent))
                                            }
                                        )
                                )
                            }
                        }
                        Text(
                            text = "Scale ${(prefs.uiScale * 100).toInt()}% · Radius ${tokens.cornerRadiusDp.toInt()}dp · ${prefs.uiDensityMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textTertiary
                        )
                    }
                }
            }

            // 1. UI Design Style Presets (One-click switch)
            item {
                StudioSectionCard("1 · UI Design Style Presets") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DesignStylePreset.entries.forEach { style ->
                            SmallPillChip(
                                text = style.label,
                                selected = prefs.designStylePreset == style,
                                onClick = { viewModel.selectDesignStylePreset(style) }
                            )
                        }
                    }
                    Text(
                        text = prefs.designStylePreset.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textTertiary
                    )
                }
            }

            // 2. Color & Surface Mode
            item {
                StudioSectionCard("2 · Color & Surface Mode") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ColorSurfaceMode.entries.forEach { mode ->
                            SmallPillChip(
                                text = mode.label,
                                selected = prefs.colorSurfaceMode == mode,
                                onClick = { viewModel.selectColorSurfaceMode(mode) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Palette Themes (${ThemePreset.entries.size})", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                    ThemePreset.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = prefs.themePreset == preset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewModel.selectTheme(preset)
                                            viewModel.selectAccent("auto")
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(preset.previewSurfaceHex),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 0.7.dp,
                                        color = if (selected) Color(preset.previewAccentHex) else Color(0x30FFFFFF)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(preset.previewAccentHex), Color(preset.previewAccentEndHex))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF0B0E14), modifier = Modifier.size(12.dp))
                                            }
                                        }
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (preset.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3. Custom Accent Color Picker (Swatches + Hex + R/G/B Sliders + Dynamic Gradient)
            item {
                StudioSectionCard("3 · Custom Accent Color Picker") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LuxuryPalettes.accentSwatches.forEach { sw ->
                            val active = prefs.accentHex.equals(sw.hex, true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(sw.color)
                                    .border(
                                        width = if (active) 2.5.dp else 0.7.dp,
                                        color = if (active) tokens.textPrimary else tokens.hairlineBorder,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        hexInput = sw.hex
                                        redChannel = sw.color.red
                                        greenChannel = sw.color.green
                                        blueChannel = sw.color.blue
                                        viewModel.selectAccent(sw.hex)
                                    }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it.take(7) },
                            label = { Text("Hex (#RRGGBB)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = LuxuryPalettes.parseHex(hexInput, tokens.primaryAccent)
                                redChannel = parsed.red
                                greenChannel = parsed.green
                                blueChannel = parsed.blue
                                viewModel.selectAccent(LuxuryPalettes.toHex(parsed))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) { Text("Apply") }
                    }
                    RgbChannelSlider("R", redChannel, Color(0xFFEF4444)) {
                        redChannel = it
                        val hex = LuxuryPalettes.toHex(Color(redChannel, greenChannel, blueChannel))
                        hexInput = hex
                        viewModel.selectAccent(hex)
                    }
                    RgbChannelSlider("G", greenChannel, Color(0xFF22C55E)) {
                        greenChannel = it
                        val hex = LuxuryPalettes.toHex(Color(redChannel, greenChannel, blueChannel))
                        hexInput = hex
                        viewModel.selectAccent(hex)
                    }
                    RgbChannelSlider("B", blueChannel, Color(0xFF3B82F6)) {
                        blueChannel = it
                        val hex = LuxuryPalettes.toHex(Color(redChannel, greenChannel, blueChannel))
                        hexInput = hex
                        viewModel.selectAccent(hex)
                    }
                    StudioToggleRow("Dynamic Gradient Accents", "Blend primary accent with complementary glow", prefs.dynamicGradientEnabled) {
                        viewModel.togglePref(PrefKeys.DYNAMIC_GRADIENT, it)
                    }
                }
            }

            // 4. Layout Modes (incl. Toggleable Vertical Tab Drawer)
            item {
                StudioSectionCard("4 · Layout Modes") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallPillChip("Top Bar", prefs.toolbarAtTop) { viewModel.selectDockLayoutMode(toolbarAtTop = true, floatingDock = false) }
                        SmallPillChip("Bottom Nav", !prefs.toolbarAtTop && !prefs.floatingBottomDock) {
                            viewModel.selectDockLayoutMode(toolbarAtTop = false, floatingDock = false)
                        }
                        SmallPillChip("Floating Pill", !prefs.toolbarAtTop && prefs.floatingBottomDock) {
                            viewModel.selectDockLayoutMode(toolbarAtTop = false, floatingDock = true)
                        }
                    }
                    StudioToggleRow(
                        title = "Vertical Tab Drawer",
                        subtitle = "Enable slide-in sidebar drawer for fast tab switching",
                        checked = prefs.verticalTabDrawerEnabled
                    ) {
                        viewModel.togglePref(PrefKeys.VERTICAL_TAB_DRAWER, it)
                    }
                    StudioToggleRow(
                        title = "Split-Screen Dual View (BETA)",
                        subtitle = "Open two independent websites simultaneously",
                        checked = state.isSplitScreen
                    ) {
                        if (it != state.isSplitScreen) viewModel.toggleSplitScreen()
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallPillChip("Card Grid", prefs.tabSwitcherStyle == TabSwitcherStyle.CARD_GRID) {
                            viewModel.selectTabSwitcherStyle(TabSwitcherStyle.CARD_GRID)
                        }
                        SmallPillChip("Carousel", prefs.tabSwitcherStyle == TabSwitcherStyle.HORIZONTAL_CAROUSEL) {
                            viewModel.selectTabSwitcherStyle(TabSwitcherStyle.HORIZONTAL_CAROUSEL)
                        }
                        SmallPillChip("List", prefs.tabSwitcherStyle == TabSwitcherStyle.VERTICAL_LIST) {
                            viewModel.selectTabSwitcherStyle(TabSwitcherStyle.VERTICAL_LIST)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolbarDensity.entries.forEach { d ->
                            SmallPillChip(d.label, prefs.toolbarDensity == d) { viewModel.selectToolbarDensity(d) }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 4, 5).forEach { cols ->
                            SmallPillChip("$cols Columns", prefs.speedDialColumns == cols) { viewModel.setSpeedDialColumns(cols) }
                        }
                    }
                }
            }

            // 5. Typography & Custom Font File Import
            item {
                StudioSectionCard("5 · Typography & Font Engine") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrowserFontPreset.entries.forEach { fp ->
                            SmallPillChip(
                                text = fp.label,
                                selected = prefs.customFontPath.orEmpty().isBlank() && prefs.fontPreset == fp,
                                onClick = {
                                    viewModel.clearCustomFont()
                                    viewModel.selectFont(fp)
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { fontPicker.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            val cPath = prefs.customFontPath
                            Text(if (!cPath.isNullOrBlank()) "Font: ${File(cPath).name.take(16)}" else "Import .ttf / .otf")
                        }
                        if (!prefs.customFontPath.isNullOrBlank()) {
                            OutlinedButton(onClick = viewModel::clearCustomFont) { Text("Reset") }
                        }
                    }
                    StudioSliderRow("Global UI Scale", "${(prefs.uiScale * 100).toInt()}%", prefs.uiScale, 0.85f..1.35f, viewModel::setUiScale)
                    StudioSliderRow("Web Page Text Zoom", "${prefs.webTextZoomPercent}%", prefs.webTextZoomPercent.toFloat(), 50f..200f) {
                        viewModel.setWebTextZoom(it.toInt())
                    }
                }
            }

            // 6. Background Wallpaper Engine
            item {
                StudioSectionCard("6 · Background Wallpaper Engine") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackgroundStyle.entries.forEach { bs ->
                            SmallPillChip(bs.label, prefs.backgroundStyle == bs) {
                                viewModel.setBackgroundStyle(bs)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Wallpaper")
                        }
                        if (!prefs.customWallpaperUri.isNullOrBlank()) {
                            OutlinedButton(onClick = viewModel::clearCustomWallpaper) { Text("Remove") }
                        }
                    }
                    StudioSliderRow("Wallpaper Blur", "${prefs.wallpaperBlur.toInt()} dp", prefs.wallpaperBlur, 0f..32f, viewModel::setWallpaperBlur)
                    StudioSliderRow("Wallpaper Dim Overlay", "${(prefs.wallpaperDim * 100).toInt()}%", prefs.wallpaperDim, 0f..0.85f, viewModel::setWallpaperDim)
                }
            }

            // 7. Micro-controls & Geometry
            item {
                StudioSectionCard("7 · Micro-controls & Geometry") {
                    StudioSliderRow("Global Corner Radius", "${prefs.cornerRadiusDp.toInt()} dp", prefs.cornerRadiusDp, 0f..28f, viewModel::setCornerRadius)
                    StudioSliderRow("Surface Glass Opacity", "${(prefs.glassOpacity * 100).toInt()}%", prefs.glassOpacity, 0.35f..1.0f, viewModel::setGlassOpacity)
                    Text("UI Density", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UiDensityMode.entries.forEach { mode ->
                            SmallPillChip(mode.label, prefs.uiDensityMode == mode) { viewModel.selectUiDensityMode(mode) }
                        }
                    }
                    Text("Animation Speed", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimationSpeedPreset.entries.forEach { speed ->
                            SmallPillChip(speed.label, prefs.animationSpeed == speed) { viewModel.selectAnimationSpeed(speed) }
                        }
                    }
                    StudioToggleRow("Reduced Motion", "Disable spring bounce & heavy transitions", prefs.reducedMotion) {
                        viewModel.togglePref(PrefKeys.REDUCED_MOTION, it)
                    }
                    StudioToggleRow("Ambient Glow", "Subtle radial glow behind brand emblem", prefs.spotlightGlowEnabled) {
                        viewModel.togglePref(PrefKeys.SPOTLIGHT_GLOW, it)
                    }
                    StudioToggleRow("Monochrome Shortcut Icons", "Neutral minimalist tile accents", prefs.monochromeEngineBadges) {
                        viewModel.togglePref(PrefKeys.MONO_BADGES, it)
                    }
                }
            }

            // 8. Theme JSON Export / Import
            item {
                StudioSectionCard("8 · Theme Config JSON") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                themeJsonInput = viewModel.exportThemeConfigJson()
                                themeJsonStatus = "Copied theme JSON to clipboard."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        Button(
                            onClick = {
                                val ok = viewModel.importThemeConfigJson(themeJsonInput)
                                themeJsonStatus = if (ok) "Theme applied live!" else "Invalid theme JSON."
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryAccent, contentColor = tokens.onPrimaryAccent)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import")
                        }
                    }
                    OutlinedTextField(
                        value = themeJsonInput,
                        onValueChange = { themeJsonInput = it },
                        placeholder = { Text("Paste exported theme JSON here…") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (themeJsonStatus.isNotBlank()) {
                        Text(themeJsonStatus, style = MaterialTheme.typography.labelSmall, color = tokens.statusSafe)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalAetherTokens.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary
            )
            content()
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalAetherTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = tokens.primaryAccent)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun RgbChannelSlider(
    channel: String,
    value: Float,
    tint: Color,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(channel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tint, modifier = Modifier.width(16.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
            modifier = Modifier.weight(1f)
        )
        Text("${(value * 255).toInt()}", style = MaterialTheme.typography.labelSmall, color = LocalAetherTokens.current.textSecondary, modifier = Modifier.width(28.dp))
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalAetherTokens.current
    HorizontalDivider(thickness = 0.5.dp, color = tokens.hairlineBorder)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textTertiary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
