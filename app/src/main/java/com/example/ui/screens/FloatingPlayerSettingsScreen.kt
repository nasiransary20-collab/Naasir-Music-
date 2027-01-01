package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import com.example.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.example.ui.components.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.components.AppThemedSwitch
import com.example.ui.components.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.Brush
import com.example.audio.FloatingPlayerService
import com.example.model.ButtonStylePreset
import com.example.model.FloatingLayoutStyle
import com.example.model.FloatingUiPreset
import com.example.storage.SettingsPreferencesManager
import com.example.ui.components.FloatingResizeBounds
import com.example.ui.components.LocalIsNeoLight
import com.example.ui.components.NeoLightColors
import com.example.ui.components.NeoLightControlBox
import com.example.ui.components.NeoLightSquareIconBadge
import com.example.ui.glassmorf.GlassmorfBackdrop
import com.example.ui.glassmorf.GlassmorfColors
import com.example.ui.glassmorf.GlassmorfControlBox
import com.example.ui.glassmorf.GlassmorfSquareIconBadge
import com.example.ui.glassmorf.LocalIsGlassmorfUi

/**
 * Dedicated Floating Player Settings Screen (Sub-Screen under Look & Feel).
 *
 * Controls:
 * 1. Switch for "Floating Desktop Player": Show interactive floating player on home screen.
 * 2. Switch for "Floating Rainbow Edge Lighting": Dynamic rotating rainbow border around floating player.
 *    (Dimmed/disabled when Floating Desktop Player is OFF).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingPlayerSettingsScreen(
    prefsManager: SettingsPreferencesManager?,
    onBack: () -> Unit = {}
) {
    val isNeoLight = LocalIsNeoLight.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    val scaffoldContent: @Composable () -> Unit = {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Floating Player",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "Desktop Overlay Preferences",
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                                    isNeoLight -> NeoLightColors.InkSecondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontSize = 12.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("floating_settings_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isNeoLight || isGlassmorfUi) Color.Transparent else MaterialTheme.colorScheme.background
                    )
                )
            },
            containerColor = if (isNeoLight || isGlassmorfUi) Color.Transparent else MaterialTheme.colorScheme.background,
            modifier = if (isNeoLight) Modifier.background(NeoLightColors.BackdropBrush) else Modifier
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FloatingPlayerSettingsContent(
                    prefsManager = prefsManager,
                    onBack = onBack
                )
            }
        }
    }
    if (isGlassmorfUi) {
        GlassmorfBackdrop { scaffoldContent() }
    } else {
        scaffoldContent()
    }
}

/**
 * Reusable content composable for the Floating Player Preferences,
 * rendered either in a standalone Scaffold or embedded within Settings sub-screen hierarchies.
 */
@Composable
fun FloatingPlayerSettingsContent(
    prefsManager: SettingsPreferencesManager?,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var isAwaitingOverlayPermission by rememberSaveable { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val initialHasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else true

    var isFloatingPlayerEnabled by remember {
        mutableStateOf(
            (prefsManager?.loadFloatingPlayerEnabled() ?: true) && initialHasPermission
        )
    }
    var isFloatingRainbowEdgeEnabled by remember {
        mutableStateOf(prefsManager?.loadFloatingRainbowEdgeEnabled() ?: true)
    }
    var floatingBorderSize by remember {
        mutableFloatStateOf((prefsManager?.loadFloatingBorderSize() ?: 5.0f).coerceIn(5.0f, 12.0f))
    }
    var floatingAnimSpeed by remember {
        mutableFloatStateOf(prefsManager?.loadFloatingAnimationSpeed() ?: 2.5f)
    }
    var floatingWindowOpacity by remember {
        mutableFloatStateOf(prefsManager?.loadFloatingWindowOpacity() ?: 0.95f)
    }
    var floatingWindowScale by remember {
        mutableFloatStateOf(prefsManager?.loadFloatingWindowScale() ?: 1.0f)
    }
    var syncWithAppUi by remember {
        mutableStateOf(prefsManager?.loadFloatingSyncWithAppUi() ?: true)
    }
    var syncButtonStyle by remember {
        mutableStateOf(prefsManager?.loadFloatingSyncButtonStyle() ?: true)
    }
    var selectedFloatingPreset by remember {
        mutableStateOf(prefsManager?.loadFloatingUiPreset() ?: FloatingUiPreset.CYBER_FROST)
    }
    var useTurntableClassic by remember {
        mutableStateOf(prefsManager?.loadFloatingTurntableClassic() ?: true)
    }
    var selectedLayoutStyle by remember {
        mutableStateOf(prefsManager?.loadFloatingLayoutStyle() ?: FloatingLayoutStyle.TURNTABLE_VINYL)
    }
    val activeAlbumArtStyle = remember(prefsManager) {
        prefsManager?.loadAlbumArtStyle() ?: "Green Hive"
    }
    val activeButtonPresetTitle = remember(prefsManager) {
        val btn = prefsManager?.loadAppButtonStyleSettings()
        if (btn?.isEnabled == true) ButtonStylePreset.fromId(btn.presetId).title else "Default"
    }

    BackHandler {
        onBack()
    }

    // Automatically launch preview overlay if floating player is enabled and permission is granted
    LaunchedEffect(isFloatingPlayerEnabled) {
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true
        if (isFloatingPlayerEnabled && hasPermission) {
            FloatingPlayerService.startPreview(context)
        }
    }

    // Keep settings slider in sync when the user drags the overlay's corner resize handle
    DisposableEffect(context, prefsManager) {
        val mainHandler = Handler(Looper.getMainLooper())
        val prefs = context.getSharedPreferences("naasir_music_user_settings", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == "key_floating_window_scale") {
                val updated = (prefsManager?.loadFloatingWindowScale() ?: 1.0f)
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    floatingWindowScale = updated
                } else {
                    mainHandler.post { floatingWindowScale = updated }
                }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    // Automatically detect when user returns from Settings.ACTION_MANAGE_OVERLAY_PERMISSION
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.canDrawOverlays(context)
                } else true

                floatingWindowScale = prefsManager?.loadFloatingWindowScale() ?: 1.0f

                if (isAwaitingOverlayPermission) {
                    isAwaitingOverlayPermission = false
                    if (hasPermission) {
                        isFloatingPlayerEnabled = true
                        prefsManager?.saveFloatingPlayerEnabled(true)
                        FloatingPlayerService.startPreview(context)
                    }
                } else {
                    isFloatingPlayerEnabled = (prefsManager?.loadFloatingPlayerEnabled() ?: true) && hasPermission
                    if (isFloatingPlayerEnabled && hasPermission) {
                        FloatingPlayerService.startPreview(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            FloatingPlayerService.stopPreview(context)
            FloatingPlayerService.stop(context)
        }
    }

    val isNeoLight = LocalIsNeoLight.current
    val isGlassmorfUi = LocalIsGlassmorfUi.current
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Card Item 1: Switch for "Floating Desktop Player"
        val playerCardContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isGlassmorfUi) {
                    GlassmorfSquareIconBadge(
                        icon = Icons.Default.PictureInPicture,
                        contentDescription = "Floating Desktop Player",
                        size = 46.dp,
                        isHighlighted = isFloatingPlayerEnabled
                    )
                } else if (isNeoLight) {
                    NeoLightSquareIconBadge(
                        icon = Icons.Default.PictureInPicture,
                        contentDescription = "Floating Desktop Player",
                        size = 46.dp,
                        isHighlighted = isFloatingPlayerEnabled
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureInPicture,
                            contentDescription = "Floating Desktop Player",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Floating Desktop Player",
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkPrimary
                            isNeoLight -> NeoLightColors.InkPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Show interactive floating player on home screen",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = 12.sp
                    )
                }
                AppThemedSwitch(
                    checked = isFloatingPlayerEnabled,
                    onCheckedChange = { checked ->
                        val hasOverlayPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            Settings.canDrawOverlays(context)
                        } else true

                        if (checked) {
                            if (!hasOverlayPermission) {
                                isAwaitingOverlayPermission = true
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        val fallback = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                        context.startActivity(fallback)
                                    } catch (_: Exception) {}
                                }
                            } else {
                                isFloatingPlayerEnabled = true
                                prefsManager?.saveFloatingPlayerEnabled(true)
                                FloatingPlayerService.startPreview(context)
                            }
                        } else {
                            isAwaitingOverlayPermission = false
                            isFloatingPlayerEnabled = false
                            prefsManager?.saveFloatingPlayerEnabled(false)
                            FloatingPlayerService.stopPreview(context)
                            FloatingPlayerService.stop(context)
                        }
                    },
                    modifier = Modifier.testTag("switch_floating_desktop_player_toggle")
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                isHighlighted = isFloatingPlayerEnabled,
                bubbleSeed = 101,
                modifier = Modifier.testTag("card_floating_desktop_player_setting")
            ) {
                playerCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                isHighlighted = isFloatingPlayerEnabled,
                modifier = Modifier.testTag("card_floating_desktop_player_setting")
            ) {
                playerCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_floating_desktop_player_setting"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                playerCardContent()
            }
        }

        AnimatedVisibility(
            visible = isFloatingPlayerEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("floating_player_expanded_controls")
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                // Section 1: 3 Floating Player UI Designs ("Turntable Vinyl", "Liquid Glass", "Slate Floating")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("floating_layout_style_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = when {
                                    isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                    isNeoLight -> NeoLightColors.AccentBlue
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Floating Player UI Design (${FloatingLayoutStyle.entries.size} Styles)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                        Text(
                            text = selectedLayoutStyle.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                isNeoLight -> NeoLightColors.AccentBlue
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val layoutRows = remember { FloatingLayoutStyle.entries.chunked(2) }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        layoutRows.forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowStyles.forEach { styleItem ->
                                    FloatingLayoutStyleCard(
                                        layoutStyle = styleItem,
                                        isSelected = selectedLayoutStyle == styleItem,
                                        isNeoLight = isNeoLight,
                                        isGlassmorfUi = isGlassmorfUi,
                                        onClick = {
                                            selectedLayoutStyle = styleItem
                                            prefsManager?.saveFloatingLayoutStyle(styleItem)
                                            FloatingPlayerService.refreshStyle(context)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("floating_layout_card_${styleItem.id}")
                                    )
                                }
                                if (rowStyles.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Card Item 1A: Turntable Blush Pearl Finish toggle
                val turntableClassicCardContent: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isGlassmorfUi) {
                            GlassmorfSquareIconBadge(
                                icon = Icons.Default.Album,
                                contentDescription = "Turntable Vinyl Pill",
                                size = 46.dp,
                                isHighlighted = useTurntableClassic
                            )
                        } else if (isNeoLight) {
                            NeoLightSquareIconBadge(
                                icon = Icons.Default.Album,
                                contentDescription = "Turntable Vinyl Pill",
                                size = 46.dp,
                                isHighlighted = useTurntableClassic
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Album,
                                    contentDescription = "Turntable Vinyl Pill",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Turntable Blush Pearl Finish",
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (useTurntableClassic) {
                                    "Classic blush-pearl vinyl chassis & crimson controls"
                                } else {
                                    "Tinting turntable pill with active UI / preset theme"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                                    isNeoLight -> NeoLightColors.InkSecondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontSize = 12.sp
                            )
                        }
                        AppThemedSwitch(
                            checked = useTurntableClassic,
                            onCheckedChange = { checked ->
                                useTurntableClassic = checked
                                prefsManager?.saveFloatingTurntableClassic(checked)
                                FloatingPlayerService.refreshStyle(context)
                            },
                            modifier = Modifier.testTag("switch_floating_turntable_classic")
                        )
                    }
                }
                val isTurntableLayoutSelected = selectedLayoutStyle == FloatingLayoutStyle.TURNTABLE_VINYL
                if (isGlassmorfUi) {
                    GlassmorfControlBox(
                        isHighlighted = useTurntableClassic && isTurntableLayoutSelected,
                        bubbleSeed = 107,
                        modifier = Modifier
                            .alpha(if (isTurntableLayoutSelected) 1f else 0.65f)
                            .testTag("card_floating_turntable_classic")
                    ) {
                        turntableClassicCardContent()
                    }
                } else if (isNeoLight) {
                    NeoLightControlBox(
                        isHighlighted = useTurntableClassic && isTurntableLayoutSelected,
                        modifier = Modifier
                            .alpha(if (isTurntableLayoutSelected) 1f else 0.65f)
                            .testTag("card_floating_turntable_classic")
                    ) {
                        turntableClassicCardContent()
                    }
                } else {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (isTurntableLayoutSelected) 1f else 0.65f)
                            .testTag("card_floating_turntable_classic"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        turntableClassicCardContent()
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

        // Card Item 1B: Switch for "Sync with App UI Design"
        val isSyncUiActive = isFloatingPlayerEnabled
        val syncUiCardContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isGlassmorfUi) {
                    GlassmorfSquareIconBadge(
                        icon = Icons.Default.AutoAwesome,
                        contentDescription = "Sync with App UI Design",
                        size = 46.dp,
                        isHighlighted = syncWithAppUi && !useTurntableClassic && isSyncUiActive
                    )
                } else if (isNeoLight) {
                    NeoLightSquareIconBadge(
                        icon = Icons.Default.AutoAwesome,
                        contentDescription = "Sync with App UI Design",
                        size = 46.dp,
                        isHighlighted = syncWithAppUi && !useTurntableClassic && isSyncUiActive
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Sync with App UI Design",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sync with App UI Design",
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkPrimary
                            isNeoLight -> NeoLightColors.InkPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            useTurntableClassic -> "Tap to sync turntable with $activeAlbumArtStyle"
                            syncWithAppUi -> "Auto-matching: $activeAlbumArtStyle"
                            else -> "Custom preset active: ${selectedFloatingPreset.title}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = 12.sp
                    )
                }
                AppThemedSwitch(
                    checked = syncWithAppUi && !useTurntableClassic,
                    enabled = isSyncUiActive,
                    onCheckedChange = { checked ->
                        syncWithAppUi = checked
                        prefsManager?.saveFloatingSyncWithAppUi(checked)
                        if (checked && useTurntableClassic) {
                            useTurntableClassic = false
                            prefsManager?.saveFloatingTurntableClassic(false)
                        }
                        FloatingPlayerService.refreshStyle(context)
                    },
                    modifier = Modifier.testTag("switch_floating_sync_app_ui")
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                isHighlighted = syncWithAppUi && !useTurntableClassic && isSyncUiActive,
                bubbleSeed = 113,
                modifier = Modifier
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_app_ui")
            ) {
                syncUiCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                isHighlighted = syncWithAppUi && !useTurntableClassic && isSyncUiActive,
                modifier = Modifier
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_app_ui")
            ) {
                syncUiCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_app_ui"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                syncUiCardContent()
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Card Item 1C: Switch for "Sync Button Style"
        val syncBtnCardContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isGlassmorfUi) {
                    GlassmorfSquareIconBadge(
                        icon = Icons.Default.SmartButton,
                        contentDescription = "Sync Button Style",
                        size = 46.dp,
                        isHighlighted = syncButtonStyle && isSyncUiActive
                    )
                } else if (isNeoLight) {
                    NeoLightSquareIconBadge(
                        icon = Icons.Default.SmartButton,
                        contentDescription = "Sync Button Style",
                        size = 46.dp,
                        isHighlighted = syncButtonStyle && isSyncUiActive
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f))
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartButton,
                            contentDescription = "Sync Button Style",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sync Button Style",
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkPrimary
                            isNeoLight -> NeoLightColors.InkPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (syncButtonStyle) {
                            "Syncing button shape, fill & glow ($activeButtonPresetTitle)"
                        } else {
                            "Using clean circular floating controls"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.InkSecondary
                            isNeoLight -> NeoLightColors.InkSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = 12.sp
                    )
                }
                AppThemedSwitch(
                    checked = syncButtonStyle,
                    enabled = isSyncUiActive,
                    onCheckedChange = { checked ->
                        syncButtonStyle = checked
                        prefsManager?.saveFloatingSyncButtonStyle(checked)
                        FloatingPlayerService.refreshStyle(context)
                    },
                    modifier = Modifier.testTag("switch_floating_sync_button_style")
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                isHighlighted = syncButtonStyle && isSyncUiActive,
                bubbleSeed = 127,
                modifier = Modifier
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_button_style")
            ) {
                syncBtnCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                isHighlighted = syncButtonStyle && isSyncUiActive,
                modifier = Modifier
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_button_style")
            ) {
                syncBtnCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isSyncUiActive) 1f else 0.45f)
                    .testTag("card_floating_sync_button_style"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                syncBtnCardContent()
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section: 10 Floating UI Presets inside Floating Player Hierarchy
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = when {
                        isGlassmorfUi -> GlassmorfColors.LuminousLilac
                        isNeoLight -> NeoLightColors.AccentBlue
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Floating UI Presets (${FloatingUiPreset.entries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Text(
                text = when {
                    useTurntableClassic -> "Blush Pearl"
                    syncWithAppUi -> "Auto Sync On"
                    else -> selectedFloatingPreset.badge
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.LuminousLilac
                    isNeoLight -> NeoLightColors.AccentBlue
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val presetRows = remember { FloatingUiPreset.entries.chunked(2) }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            presetRows.forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPresets.forEach { preset ->
                        val isPresetSelected = !useTurntableClassic && !syncWithAppUi && selectedFloatingPreset == preset
                        FloatingUiPresetCard(
                            preset = preset,
                            isSelected = isPresetSelected,
                            enabled = isSyncUiActive,
                            isNeoLight = isNeoLight,
                            isGlassmorfUi = isGlassmorfUi,
                            onClick = {
                                selectedFloatingPreset = preset
                                syncWithAppUi = false
                                useTurntableClassic = false
                                prefsManager?.saveFloatingUiPreset(preset)
                                prefsManager?.saveFloatingSyncWithAppUi(false)
                                prefsManager?.saveFloatingTurntableClassic(false)
                                FloatingPlayerService.refreshStyle(context)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowPresets.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Card Item: Player Size (Adjustable Resize Slider)
        val isScaleActive = isFloatingPlayerEnabled
        val scaleCardContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGlassmorfUi) {
                        GlassmorfSquareIconBadge(
                            icon = Icons.Default.AspectRatio,
                            contentDescription = "Player Size",
                            size = 46.dp,
                            isHighlighted = isScaleActive
                        )
                    } else if (isNeoLight) {
                        NeoLightSquareIconBadge(
                            icon = Icons.Default.AspectRatio,
                            contentDescription = "Player Size",
                            size = 46.dp,
                            isHighlighted = isScaleActive
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AspectRatio,
                                contentDescription = "Player Size",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Player Size (Resize)",
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (abs(floatingWindowScale - 1.0f) > 0.01f && isScaleActive) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    isGlassmorfUi -> GlassmorfColors.LuminousLilac.copy(alpha = 0.16f)
                                                    isNeoLight -> NeoLightColors.AccentBlue.copy(alpha = 0.12f)
                                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                }
                                            )
                                            .clickable {
                                                floatingWindowScale = 1.0f
                                                prefsManager?.saveFloatingWindowScale(1.0f)
                                                FloatingPlayerService.updateScale(context, 1.0f)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("btn_reset_floating_window_scale"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                                isNeoLight -> NeoLightColors.AccentBlue
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = "${(floatingWindowScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                        isNeoLight -> NeoLightColors.AccentBlue
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Slider or drag bottom-right corner grip on floating player",
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.InkSecondary
                                isNeoLight -> NeoLightColors.InkSecondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = floatingWindowScale.coerceIn(FloatingResizeBounds.MIN_SCALE, FloatingResizeBounds.MAX_SCALE),
                    enabled = isScaleActive,
                    onValueChange = { rawScale ->
                        val clamped = rawScale.coerceIn(FloatingResizeBounds.MIN_SCALE, FloatingResizeBounds.MAX_SCALE)
                        floatingWindowScale = clamped
                        prefsManager?.saveFloatingWindowScale(clamped)
                        FloatingPlayerService.updateScale(context, clamped)
                    },
                    valueRange = FloatingResizeBounds.MIN_SCALE..FloatingResizeBounds.MAX_SCALE,
                    steps = 26,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slider_floating_window_scale")
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                bubbleSeed = 129,
                modifier = Modifier
                    .alpha(if (isScaleActive) 1f else 0.45f)
                    .testTag("card_floating_scale_setting")
            ) {
                scaleCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                modifier = Modifier
                    .alpha(if (isScaleActive) 1f else 0.45f)
                    .testTag("card_floating_scale_setting")
            ) {
                scaleCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isScaleActive) 1f else 0.45f)
                    .testTag("card_floating_scale_setting"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                scaleCardContent()
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Card Item: Window Opacity Slider
        val isOpacityActive = isFloatingPlayerEnabled
        val opacityCardContent: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGlassmorfUi) {
                        GlassmorfSquareIconBadge(
                            icon = Icons.Default.Visibility,
                            contentDescription = "Window Opacity",
                            size = 46.dp,
                            isHighlighted = isOpacityActive
                        )
                    } else if (isNeoLight) {
                        NeoLightSquareIconBadge(
                            icon = Icons.Default.Visibility,
                            contentDescription = "Window Opacity",
                            size = 46.dp,
                            isHighlighted = isOpacityActive
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f))
                                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "Window Opacity",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Window Opacity",
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${(floatingWindowOpacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                    isNeoLight -> NeoLightColors.AccentBlue
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Adjust transparency of floating player on desktop",
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.InkSecondary
                                isNeoLight -> NeoLightColors.InkSecondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = floatingWindowOpacity,
                    enabled = isOpacityActive,
                    onValueChange = {
                        floatingWindowOpacity = it
                        prefsManager?.saveFloatingWindowOpacity(it)
                        FloatingPlayerService.updateOpacity(context, it)
                    },
                    valueRange = 0.20f..1.0f,
                    steps = 15,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slider_floating_window_opacity")
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                bubbleSeed = 131,
                modifier = Modifier
                    .alpha(if (isOpacityActive) 1f else 0.45f)
                    .testTag("card_floating_opacity_setting")
            ) {
                opacityCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                modifier = Modifier
                    .alpha(if (isOpacityActive) 1f else 0.45f)
                    .testTag("card_floating_opacity_setting")
            ) {
                opacityCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isOpacityActive) 1f else 0.45f)
                    .testTag("card_floating_opacity_setting"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                opacityCardContent()
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Card Item 2: Switch for "Floating Rainbow Edge Lighting"
        // (Dimmed and disabled when Floating Desktop Player is OFF)
        val isRainbowActive = isFloatingPlayerEnabled
        val rainbowCardContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGlassmorfUi) {
                        GlassmorfSquareIconBadge(
                            icon = Icons.Default.FlashOn,
                            contentDescription = "Floating Rainbow Edge Lighting",
                            size = 46.dp,
                            isHighlighted = isFloatingRainbowEdgeEnabled && isRainbowActive
                        )
                    } else if (isNeoLight) {
                        NeoLightSquareIconBadge(
                            icon = Icons.Default.FlashOn,
                            contentDescription = "Floating Rainbow Edge Lighting",
                            size = 46.dp,
                            isHighlighted = isFloatingRainbowEdgeEnabled && isRainbowActive
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = "Floating Rainbow Edge Lighting",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Floating Rainbow Edge Lighting",
                            style = MaterialTheme.typography.titleMedium,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.InkPrimary
                                isNeoLight -> NeoLightColors.InkPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Dynamic rotating rainbow border around floating player",
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                isGlassmorfUi -> GlassmorfColors.InkSecondary
                                isNeoLight -> NeoLightColors.InkSecondary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 12.sp
                        )
                    }
                    AppThemedSwitch(
                        checked = isFloatingRainbowEdgeEnabled && isRainbowActive,
                        enabled = isRainbowActive,
                        onCheckedChange = { checked ->
                            isFloatingRainbowEdgeEnabled = checked
                            prefsManager?.saveFloatingRainbowEdgeEnabled(checked)
                            FloatingPlayerService.updateRainbowEdge(context, checked, floatingBorderSize, floatingAnimSpeed)
                        },
                        modifier = Modifier.testTag("switch_floating_rainbow_edge_toggle")
                    )
                }

                if (isFloatingRainbowEdgeEnabled && isRainbowActive) {
                    HorizontalDivider(
                        color = when {
                            isGlassmorfUi -> GlassmorfColors.SubtleGlassOutline
                            isNeoLight -> NeoLightColors.LightBlueOutline.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Border Size Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Border Size",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "${(floatingBorderSize.coerceIn(5.0f, 12.0f) * 10).roundToInt() / 10f} dp",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                    isNeoLight -> NeoLightColors.AccentBlue
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Slider(
                            value = floatingBorderSize.coerceIn(5.0f, 12.0f),
                            onValueChange = {
                                floatingBorderSize = it
                                prefsManager?.saveFloatingBorderSize(it)
                                FloatingPlayerService.updateRainbowEdge(context, isFloatingRainbowEdgeEnabled, it, floatingAnimSpeed)
                            },
                            valueRange = 5.0f..12.0f,
                            steps = 13,
                            modifier = Modifier.fillMaxWidth().testTag("slider_floating_border_size")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Animation Speed Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Animation Speed",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.InkPrimary
                                    isNeoLight -> NeoLightColors.InkPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "${(floatingAnimSpeed * 10).roundToInt() / 10f} s",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isGlassmorfUi -> GlassmorfColors.LuminousLilac
                                    isNeoLight -> NeoLightColors.AccentBlue
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Slider(
                            value = floatingAnimSpeed,
                            onValueChange = {
                                floatingAnimSpeed = it
                                prefsManager?.saveFloatingAnimationSpeed(it)
                                FloatingPlayerService.updateRainbowEdge(context, isFloatingRainbowEdgeEnabled, floatingBorderSize, it)
                            },
                            valueRange = 0.5f..5.0f,
                            steps = 8,
                            modifier = Modifier.fillMaxWidth().testTag("slider_floating_anim_speed")
                        )
                    }
                }
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(
                isHighlighted = isFloatingRainbowEdgeEnabled && isRainbowActive,
                bubbleSeed = 139,
                modifier = Modifier
                    .alpha(if (isRainbowActive) 1f else 0.45f)
                    .testTag("card_floating_rainbow_edge_setting")
            ) {
                rainbowCardContent()
            }
        } else if (isNeoLight) {
            NeoLightControlBox(
                isHighlighted = isFloatingRainbowEdgeEnabled && isRainbowActive,
                modifier = Modifier
                    .alpha(if (isRainbowActive) 1f else 0.45f)
                    .testTag("card_floating_rainbow_edge_setting")
            ) {
                rainbowCardContent()
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isRainbowActive) 1f else 0.45f)
                    .testTag("card_floating_rainbow_edge_setting"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                rainbowCardContent()
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Info Card explaining Desktop Overlay mechanics
        val infoContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = when {
                        isGlassmorfUi -> GlassmorfColors.LuminousLilac
                        isNeoLight -> NeoLightColors.AccentBlue
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "When enabled, pressing Home or using the Minimize button on the Now Playing screen will launch the interactive floating player over your desktop with scrubbable seekbar and full playback controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkSecondary
                        isNeoLight -> NeoLightColors.InkSecondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
        if (isGlassmorfUi) {
            GlassmorfControlBox(bubbleSeed = 149) { infoContent() }
        } else if (isNeoLight) {
            NeoLightControlBox { infoContent() }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                infoContent()
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FloatingLayoutStyleCard(
    layoutStyle: FloatingLayoutStyle,
    isSelected: Boolean,
    isNeoLight: Boolean,
    isGlassmorfUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (layoutStyle) {
        FloatingLayoutStyle.LIQUID_GLASS -> Color(0xFF934CFF)
        FloatingLayoutStyle.SLATE_FLOATING -> Color(0xFF28D2EA)
        FloatingLayoutStyle.TURNTABLE_VINYL -> Color(0xFFCB4A52)
    }
    val secondary = when (layoutStyle) {
        FloatingLayoutStyle.LIQUID_GLASS -> Color(0xFF3FD8FF)
        FloatingLayoutStyle.SLATE_FLOATING -> Color(0xFF8E68FF)
        FloatingLayoutStyle.TURNTABLE_VINYL -> Color(0xFFE96873)
    }
    val borderColor = when {
        isSelected -> accent
        isNeoLight -> NeoLightColors.LightBlueOutline.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    }

    val cardBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when (layoutStyle) {
                            FloatingLayoutStyle.LIQUID_GLASS -> Brush.linearGradient(
                                listOf(
                                    Color(0xFFEAF6FF),
                                    Color(0xFFF3EBFF),
                                    Color(0xFFFEEBFF)
                                )
                            )
                            FloatingLayoutStyle.SLATE_FLOATING -> Brush.linearGradient(
                                listOf(
                                    Color(0xFFE1E7F0),
                                    Color(0xFFC5CEDB),
                                    Color(0xFFA7B1C0)
                                )
                            )
                            FloatingLayoutStyle.TURNTABLE_VINYL -> Brush.verticalGradient(
                                listOf(Color(0xFFF2E9E9), Color(0xFFD5BEC0))
                            )
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when (layoutStyle) {
                            FloatingLayoutStyle.LIQUID_GLASS -> Color(0xFFB388FF).copy(alpha = 0.55f)
                            FloatingLayoutStyle.SLATE_FLOATING -> Color.White.copy(alpha = 0.85f)
                            FloatingLayoutStyle.TURNTABLE_VINYL -> Color.White.copy(alpha = 0.75f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                when (layoutStyle) {
                    FloatingLayoutStyle.TURNTABLE_VINYL -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF141417))
                                    .border(1.5.dp, Color(0xFF494345), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF282223).copy(alpha = 0.8f))
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFA0A5AC))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFA0A5AC))
                                    )
                                }
                            }
                        }
                    }
                    FloatingLayoutStyle.SLATE_FLOATING -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini obsidian dial with cyan-violet halo & waveform bars
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF232832), Color(0xFF101319))
                                        )
                                    )
                                    .border(
                                        width = 1.8.dp,
                                        brush = Brush.linearGradient(listOf(accent, secondary)),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(7.dp, 13.dp, 17.dp, 11.dp, 7.dp).forEach { barH ->
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(barH)
                                                .clip(CircleShape)
                                                .background(Color(0xFF5CF4FF))
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.75f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF1A1E27))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Brush.horizontalGradient(listOf(accent, Color(0xFF6B7382))))
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF171B24))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF141821))
                                            .border(1.3.dp, Color(0xFF4BE8FA), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF171B24))
                                    )
                                }
                            }
                        }
                    }
                    FloatingLayoutStyle.LIQUID_GLASS -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF261E63), Color(0xFF6B3E9E))
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.82f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(secondary, accent, Color(0xFFE74CD4))
                                        )
                                    )
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.9f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFFE34FD8)))
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.9f))
                                )
                            }
                        }
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = layoutStyle.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = layoutStyle.badge,
                        color = accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = layoutStyle.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                    isNeoLight -> NeoLightColors.InkSecondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                maxLines = 2
            )
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = isSelected,
            bubbleSeed = layoutStyle.ordinal * 31 + 11,
            onClick = onClick,
            modifier = modifier
        ) { cardBody() }
    } else {
        Card(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 0.dp),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
        ) { cardBody() }
    }
}

@Composable
private fun FloatingUiPresetCard(
    preset: FloatingUiPreset,
    isSelected: Boolean,
    enabled: Boolean,
    isNeoLight: Boolean,
    isGlassmorfUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = preset.appearance
    val accent = Color(app.accentPrimaryHex)
    val accent2 = Color(app.accentSecondaryHex)
    val cardTop = Color(app.cardBgTopHex)
    val cardBottom = Color(app.cardBgBottomHex)
    val borderColor = when {
        isSelected -> accent
        isNeoLight -> NeoLightColors.LightBlueOutline.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    }

    val presetBody: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Mini Floating Player Preview Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(cardTop, cardBottom)))
                    .border(
                        width = 1.dp,
                        color = Color(app.borderColorHex).copy(alpha = app.borderAlpha.coerceIn(0.2f, 0.9f)),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mini Disc Preview
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(app.discBgHex))
                            .border(1.5.dp, Color(app.discRingHex), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                    Spacer(modifier = Modifier.width(7.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(app.titleColorHex).copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Brush.horizontalGradient(listOf(accent2, accent)))
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent, accent2)))
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color(app.playButtonContentHex),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isGlassmorfUi -> GlassmorfColors.InkPrimary
                        isNeoLight -> NeoLightColors.InkPrimary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = preset.badge,
                        color = if (app.isLightSurface && isNeoLight) accent else accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = preset.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isGlassmorfUi -> GlassmorfColors.InkSecondary
                    isNeoLight -> NeoLightColors.InkSecondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                maxLines = 2
            )
        }
    }

    if (isGlassmorfUi) {
        GlassmorfControlBox(
            isHighlighted = isSelected,
            bubbleSeed = preset.ordinal * 19 + 5,
            onClick = if (enabled) onClick else null,
            modifier = modifier
                .alpha(if (enabled) 1f else 0.55f)
                .testTag("floating_preset_card_${preset.id}")
        ) { presetBody() }
    } else {
        Card(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.55f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .testTag("floating_preset_card_${preset.id}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isNeoLight) NeoLightColors.CardTop else MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 0.dp),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
        ) { presetBody() }
    }
}
