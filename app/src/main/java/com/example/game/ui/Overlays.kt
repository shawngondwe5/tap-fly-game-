package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameHudState
import com.example.game.model.GameSettings
import com.example.game.model.LiftSensitivity
import com.example.ui.theme.BrassAccent
import com.example.ui.theme.DeepLagoonCard
import com.example.ui.theme.DeepLagoonCardBorder
import com.example.ui.theme.HudPillScrim
import com.example.ui.theme.InkDark
import com.example.ui.theme.MistAqua
import com.example.ui.theme.SunCream
import com.example.ui.theme.SunGold
import com.example.ui.theme.TerracottaDark
import com.example.ui.theme.TerracottaPrimary

@Composable
fun MenuOverlay(
    hud: GameHudState,
    onPlay: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top-right quick utility bar
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FrostedIconButton(
                icon = if (hud.settings.sfxEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                contentDescription = stringResource(R.string.action_toggle_sound),
                active = hud.settings.sfxEnabled,
                testTag = "menu_sfx_toggle",
                onClick = onToggleSfx
            )
            FrostedIconButton(
                icon = if (hud.settings.musicEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                contentDescription = stringResource(R.string.action_toggle_music),
                active = hud.settings.musicEnabled,
                testTag = "menu_music_toggle",
                onClick = onToggleMusic
            )
            FrostedIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_settings_button),
                active = true,
                testTag = "menu_settings_button",
                onClick = onOpenSettings
            )
        }

        // Center-stage hero emblem, PLAY button & stats
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    letterSpacing = 4.sp,
                    shadow = Shadow(
                        color = Color(0xAA062230),
                        offset = Offset(0f, 6f),
                        blurRadius = 18f
                    )
                ),
                color = SunCream,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            // Ornamental brass wing divider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(listOf(Color.Transparent, SunGold))
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = SunGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.title_tagline).uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        letterSpacing = 2.8.sp,
                        shadow = Shadow(
                            color = Color(0x99062230),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    color = SunCream.copy(alpha = 0.92f)
                )
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = SunGold,
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(listOf(SunGold, Color.Transparent))
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary sculpted PLAY button
            Button(
                onClick = onPlay,
                modifier = Modifier
                    .height(60.dp)
                    .widthIn(min = 216.dp)
                    .shadow(14.dp, RoundedCornerShape(32.dp), ambientColor = TerracottaDark, spotColor = Color.Black)
                    .border(2.dp, SunCream.copy(alpha = 0.55f), RoundedCornerShape(32.dp))
                    .testTag("play_button"),
                shape = RoundedCornerShape(32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracottaPrimary,
                    contentColor = SunCream
                ),
                contentPadding = PaddingValues(horizontal = 32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_play),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Best score & collected stars row tucked cleanly below PLAY
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatPill(
                    icon = Icons.Rounded.EmojiEvents,
                    iconTint = SunGold,
                    label = stringResource(R.string.label_best),
                    value = hud.bestScore.toString(),
                    contentDescription = stringResource(R.string.cd_best_badge)
                )
                StatPill(
                    icon = Icons.Rounded.Star,
                    iconTint = SunGold,
                    label = stringResource(R.string.label_stars),
                    value = hud.totalStars.toString(),
                    contentDescription = stringResource(R.string.cd_star_icon)
                )
            }
        }
    }
}

@Composable
fun GameplayHud(
    hud: GameHudState,
    onPause: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top-left Score + Distance glass pill
        Surface(
            modifier = Modifier.align(Alignment.TopStart),
            shape = RoundedCornerShape(24.dp),
            color = HudPillScrim,
            border = BorderStroke(1.dp, DeepLagoonCardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = stringResource(R.string.label_score),
                        style = MaterialTheme.typography.labelSmall,
                        color = MistAqua.copy(alpha = 0.85f)
                    )
                    Text(
                        text = hud.score.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SunCream
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(DeepLagoonCardBorder)
                )
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = stringResource(R.string.label_distance),
                        style = MaterialTheme.typography.labelSmall,
                        color = MistAqua.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${hud.distanceMeters}m",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = SunCream.copy(alpha = 0.94f)
                    )
                }
            }
        }

        // Top-center World Transition Banner positioned cleanly beneath top HUD row
        AnimatedVisibility(
            visible = hud.worldBannerVisible && hud.worldBannerTextRes != null,
            enter = fadeIn(tween(450)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(650)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp)
        ) {
            hud.worldBannerTextRes?.let { nameRes ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepLagoonCard.copy(alpha = 0.86f),
                    border = BorderStroke(1.2.dp, SunGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = SunGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(nameRes).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.8.sp),
                            color = SunCream
                        )
                    }
                }
            }
        }

        // Near-miss exhilarating bonus toast
        AnimatedVisibility(
            visible = hud.nearMissFlash,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(tween(320)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 112.dp)
        ) {
            Text(
                text = "CLOSE CALL +10",
                style = MaterialTheme.typography.labelLarge.copy(
                    shadow = Shadow(Color(0xBB000000), Offset(0f, 2f), 8f)
                ),
                color = SunGold
            )
        }

        // Top-right Stars + Pause button
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = HudPillScrim,
                border = BorderStroke(1.dp, DeepLagoonCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = stringResource(R.string.cd_star_icon),
                        tint = SunGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = hud.starsThisRun.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = SunCream
                    )
                }
            }
            FrostedIconButton(
                icon = Icons.Outlined.Pause,
                contentDescription = stringResource(R.string.action_pause),
                active = true,
                testTag = "pause_button",
                onClick = onPause
            )
        }

        // Brief fading one-touch control hint
        AnimatedVisibility(
            visible = hud.showControlHint,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(550)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = HudPillScrim.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, DeepLagoonCardBorder)
            ) {
                Text(
                    text = stringResource(R.string.label_hold_hint),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, letterSpacing = 1.4.sp),
                    color = SunCream,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun PauseOverlay(
    hud: GameHudState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onMenu: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit
) {
    GlassModalBackdrop {
        GlassCard(modifier = Modifier.widthIn(max = 380.dp)) {
            Text(
                text = stringResource(R.string.label_paused),
                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 1.5.sp),
                color = SunCream
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${hud.score} pts  •  ${hud.distanceMeters}m",
                style = MaterialTheme.typography.bodyLarge,
                color = MistAqua
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedIconButton(
                    icon = if (hud.settings.sfxEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                    contentDescription = stringResource(R.string.action_toggle_sound),
                    active = hud.settings.sfxEnabled,
                    testTag = "pause_sfx_toggle",
                    onClick = onToggleSfx
                )
                FrostedIconButton(
                    icon = if (hud.settings.musicEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                    contentDescription = stringResource(R.string.action_toggle_music),
                    active = hud.settings.musicEnabled,
                    testTag = "pause_music_toggle",
                    onClick = onToggleMusic
                )
                FrostedIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    active = true,
                    testTag = "pause_settings_button",
                    onClick = onOpenSettings
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("resume_button"),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracottaPrimary,
                    contentColor = SunCream
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_restart_button"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.2.dp, DeepLagoonCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SunCream)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_menu_button"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.2.dp, DeepLagoonCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SunCream)
                ) {
                    Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_main_menu), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: GameHudState,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    GlassModalBackdrop {
        GlassCard(modifier = Modifier.widthIn(max = 420.dp)) {
            if (hud.isNewRecord) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SunGold,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = InkDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.label_new_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkDark
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.label_game_over),
                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 1.6.sp),
                color = SunCream
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Clean 2x2 portrait stat grid so values stay large and legible
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.label_score),
                        value = hud.score.toString(),
                        highlight = true
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.label_best),
                        value = hud.bestScore.toString()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.label_distance),
                        value = "${hud.distanceMeters}m"
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.label_stars),
                        value = hud.starsThisRun.toString()
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(52.dp)
                        .testTag("restart_button"),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerracottaPrimary,
                        contentColor = SunCream
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_restart),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                OutlinedButton(
                    onClick = onMenu,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("gameover_menu_button"),
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.2.dp, DeepLagoonCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SunCream)
                ) {
                    Icon(Icons.Outlined.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_main_menu),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetBest: () -> Unit,
    onClose: () -> Unit
) {
    var resetMessageShown by remember { mutableStateOf(false) }

    GlassModalBackdrop {
        GlassCard(modifier = Modifier.widthIn(max = 440.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = SunCream
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = SunCream
                    )
                }
            }

            HorizontalDivider(
                color = DeepLagoonCardBorder,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingToggleRow(
                    title = stringResource(R.string.settings_sfx),
                    checked = settings.sfxEnabled,
                    testTag = "settings_sfx_switch",
                    onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) }
                )
                SettingToggleRow(
                    title = stringResource(R.string.settings_music),
                    checked = settings.musicEnabled,
                    testTag = "settings_music_switch",
                    onCheckedChange = { onUpdateSettings(settings.copy(musicEnabled = it)) }
                )
                SettingToggleRow(
                    title = stringResource(R.string.settings_engine),
                    checked = settings.engineEnabled,
                    testTag = "settings_engine_switch",
                    onCheckedChange = { onUpdateSettings(settings.copy(engineEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_sensitivity),
                    style = MaterialTheme.typography.labelLarge,
                    color = MistAqua
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiftSensitivity.entries.forEach { option ->
                        val selected = settings.liftSensitivity == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onUpdateSettings(settings.copy(liftSensitivity = option)) }
                                .testTag("sensitivity_${option.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) TerracottaPrimary else Color(0x5506202F),
                            border = BorderStroke(
                                1.dp,
                                if (selected) SunCream.copy(alpha = 0.7f) else DeepLagoonCardBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(option.labelRes),
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = SunCream
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetBest()
                            resetMessageShown = true
                        },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BrassAccent.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SunGold),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_best_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_reset_best),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (resetMessageShown) {
                        Text(
                            text = stringResource(R.string.settings_reset_confirm),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistAqua
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassModalBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66041724))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cardScale"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = ((scale - 0.85f) / 0.15f).coerceIn(0f, 1f)
            }
            .shadow(20.dp, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = DeepLagoonCard.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, DeepLagoonCardBorder)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

@Composable
private fun FrostedIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        shape = CircleShape,
        color = HudPillScrim,
        border = BorderStroke(1.dp, if (active) DeepLagoonCardBorder else Color(0x44FFFFFF)),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) SunCream else SunCream.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    contentDescription: String
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = HudPillScrim,
        border = BorderStroke(1.dp, DeepLagoonCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MistAqua.copy(alpha = 0.85f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = SunCream
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) TerracottaPrimary.copy(alpha = 0.25f) else Color(0x5506202F),
        border = BorderStroke(1.dp, if (highlight) SunGold.copy(alpha = 0.7f) else DeepLagoonCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MistAqua.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (highlight) SunGold else SunCream
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = SunCream
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = SunCream,
                checkedTrackColor = TerracottaPrimary,
                uncheckedThumbColor = MistAqua,
                uncheckedTrackColor = Color(0x6606202F)
            )
        )
    }
}
