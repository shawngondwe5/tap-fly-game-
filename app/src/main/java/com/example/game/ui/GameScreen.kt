package com.example.game.ui

import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.audio.SoundEngine
import com.example.game.engine.GameEngine
import com.example.game.model.GameHudState
import com.example.game.model.GamePhase
import com.example.game.model.WorldTheme
import com.example.game.render.WorldRenderer.renderWorld
import com.example.game.storage.GamePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val canvasCd = stringResource(R.string.cd_game_canvas)

    var hud by remember { mutableStateOf(GameHudState()) }
    var showSettings by remember { mutableStateOf(false) }
    var frameTrigger by remember { mutableLongStateOf(0L) }
    var backdrops by remember { mutableStateOf<Map<WorldTheme, ImageBitmap>>(emptyMap()) }

    val preferences = remember { GamePreferences(context) }
    val soundEngine = remember { SoundEngine() }
    val engine = remember {
        GameEngine(
            preferences = preferences,
            soundEngine = soundEngine,
            onHudUpdate = { newHud -> hud = newHud }
        )
    }

    val focusRequester = remember { FocusRequester() }

    // Decode all 4 painterly world panoramic backdrops off the main thread
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val map = mutableMapOf<WorldTheme, ImageBitmap>()
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                inScaled = false
            }
            for (world in WorldTheme.entries) {
                val bmp = BitmapFactory.decodeResource(context.resources, world.backdropRes, opts)
                if (bmp != null) {
                    map[world] = bmp.asImageBitmap()
                }
            }
            map
        }
        backdrops = loaded
    }

    // Lifecycle audio & auto-pause management
    DisposableEffect(lifecycleOwner) {
        soundEngine.start()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    engine.pauseGame()
                    soundEngine.stop()
                }
                Lifecycle.Event.ON_RESUME -> {
                    soundEngine.start()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundEngine.stop()
        }
    }

    // High-precision 60fps+ game loop synchronized to display VSync via withFrameNanos
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    engine.tick(dt)
                }
                lastNanos = frameNanos
                frameTrigger = frameNanos
            }
        }
    }

    // Keep the display awake only during an active flight, not on menus or pause screens.
    DisposableEffect(view, hud.phase) {
        view.keepScreenOn = hud.phase == GamePhase.PLAYING
        onDispose { view.keepScreenOn = false }
    }

    // Native Android haptics make collectibles and close calls feel responsive.
    // This uses platform feedback only; no vibration permission or third-party SDK is needed.
    LaunchedEffect(hud.starsThisRun) {
        if (hud.starsThisRun > 0) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    LaunchedEffect(hud.nearMissFlash) {
        if (hud.nearMissFlash) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }
    LaunchedEffect(hud.phase) {
        if (hud.phase == GamePhase.GAME_OVER) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // Request keyboard focus for desktop/Chromebook Space/Up/W flight controls
    LaunchedEffect(hud.phase) {
        if (hud.phase == GamePhase.PLAYING) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    // Android back gesture handling for modals and pausing
    BackHandler(enabled = showSettings || hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
        when {
            showSettings -> showSettings = false
            hud.phase == GamePhase.PLAYING -> engine.pauseGame()
            hud.phase == GamePhase.PAUSED -> engine.resumeGame()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                val isClimbKey = event.key == Key.Spacebar || event.key == Key.DirectionUp || event.key == Key.W
                val isPauseKey = event.key == Key.P || event.key == Key.Escape
                when {
                    isClimbKey && hud.phase == GamePhase.PLAYING -> {
                        if (event.type == KeyEventType.KeyDown) {
                            engine.setClimbing(true)
                            true
                        } else if (event.type == KeyEventType.KeyUp) {
                            engine.setClimbing(false)
                            true
                        } else false
                    }
                    isClimbKey && hud.phase == GamePhase.MENU && event.type == KeyEventType.KeyDown -> {
                        engine.startNewRun()
                        true
                    }
                    isPauseKey && event.type == KeyEventType.KeyDown -> {
                        when {
                            showSettings -> showSettings = false
                            hud.phase == GamePhase.PLAYING -> engine.pauseGame()
                            hud.phase == GamePhase.PAUSED -> engine.resumeGame()
                        }
                        true
                    }
                    else -> false
                }
            }
            .onSizeChanged { size ->
                engine.updateViewport(size.width.toFloat(), size.height.toFloat())
            }
    ) {
        // Full-bleed living painterly world Canvas with multi-touch & mouse hold support
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = canvasCd }
                .testTag("game_canvas")
                .pointerInput(hud.phase, showSettings) {
                    if (hud.phase == GamePhase.PLAYING && !showSettings) {
                        awaitEachGesture {
                            // Keep climbing as long as at least one pointer (finger/mouse) is pressed
                            while (true) {
                                val event = awaitPointerEvent()
                                val anyPressed = event.changes.any { it.pressed }
                                engine.setClimbing(anyPressed)
                                if (!anyPressed) break
                            }
                        }
                    }
                }
        ) {
            // Read frameTrigger inside draw scope so only Canvas redraws at 60fps+ without recomposing overlays
            @Suppress("UNUSED_EXPRESSION")
            frameTrigger
            renderWorld(engine = engine, backdrops = backdrops)
        }

        // Phase-specific minimal UI overlays
        when (hud.phase) {
            GamePhase.MENU -> if (!showSettings) {
                MenuOverlay(
                    hud = hud,
                    onPlay = { engine.startNewRun() },
                    onOpenSettings = {
                        soundEngine.playButtonClick()
                        showSettings = true
                    },
                    onToggleSfx = {
                        val next = hud.settings.copy(sfxEnabled = !hud.settings.sfxEnabled)
                        engine.updateSettings(next)
                        if (next.sfxEnabled) soundEngine.playButtonClick()
                    },
                    onToggleMusic = {
                        soundEngine.playButtonClick()
                        engine.updateSettings(hud.settings.copy(musicEnabled = !hud.settings.musicEnabled))
                    }
                )
            }
            GamePhase.PLAYING -> {
                GameplayHud(
                    hud = hud,
                    onPause = { engine.pauseGame() }
                )
            }
            GamePhase.PAUSED -> if (!showSettings) {
                PauseOverlay(
                    hud = hud,
                    onResume = { engine.resumeGame() },
                    onRestart = { engine.startNewRun() },
                    onOpenSettings = {
                        soundEngine.playButtonClick()
                        showSettings = true
                    },
                    onMenu = { engine.returnToMenu() },
                    onToggleSfx = {
                        val next = hud.settings.copy(sfxEnabled = !hud.settings.sfxEnabled)
                        engine.updateSettings(next)
                        if (next.sfxEnabled) soundEngine.playButtonClick()
                    },
                    onToggleMusic = {
                        soundEngine.playButtonClick()
                        engine.updateSettings(hud.settings.copy(musicEnabled = !hud.settings.musicEnabled))
                    }
                )
            }
            GamePhase.GAME_OVER -> if (!showSettings) {
                GameOverOverlay(
                    hud = hud,
                    onRestart = { engine.startNewRun() },
                    onMenu = { engine.returnToMenu() }
                )
            }
        }

        if (showSettings) {
            SettingsOverlay(
                settings = hud.settings,
                onUpdateSettings = { updated ->
                    soundEngine.playButtonClick()
                    engine.updateSettings(updated)
                },
                onResetBest = {
                    soundEngine.playButtonClick()
                    engine.resetBestScore()
                },
                onClose = {
                    soundEngine.playButtonClick()
                    showSettings = false
                }
            )
        }
    }
}
