package com.pronotes.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pronotes.app.data.SettingsStore
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pronotes.app.editor.EditorScreen
import com.pronotes.app.library.LibraryScreen
import com.pronotes.app.reader.BookReaderHubScreen
import com.pronotes.app.reader.BookReaderScreen
import com.pronotes.app.settings.SettingsScreen
import com.pronotes.app.ui.ProNotesTheme
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

object BuildConfigInfo {
    fun versionName(context: Context): String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
}

data class PendingImport(
    val uris: List<Uri> = emptyList(),
    val text: String? = null,
    val title: String? = null,
)

@androidx.compose.runtime.Immutable
private data class RootSettingsSlice(
    val screenRefreshRate: com.pronotes.app.data.ScreenRefreshRate,
    val proCraftEnabled: Boolean,
    val onboardingDone: Boolean,
    val featureGuideSeen: Boolean,
    val lastSeenVersionCode: Int,
)

class MainActivity : ComponentActivity() {
    private var widgetAction by mutableStateOf("")
    private var pendingImport by mutableStateOf<PendingImport?>(null)

    private var displayListener: android.hardware.display.DisplayManager.DisplayListener? = null

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (com.pronotes.app.editor.StylusButtonTracker.isStylusKeyEvent(event) &&
            com.pronotes.app.editor.StylusKeyBridge.dispatch(event)
        ) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableHighRefreshRate()
    }

    private fun enableHighRefreshRate(
        preference: com.pronotes.app.data.ScreenRefreshRate = SettingsStore.get(this).settings.value.screenRefreshRate,
    ) {
        if (isFinishing || isDestroyed) return
        runCatching {
            val disp = com.pronotes.app.ui.DisplayRefreshController.displayOf(this)
            com.pronotes.app.ui.DisplayRefreshController.applyToWindow(window, disp, preference)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        enableHighRefreshRate()
        window.decorView.post { enableHighRefreshRate() }
        val dm = getSystemService(android.hardware.display.DisplayManager::class.java)
        if (dm != null) {
            val listener = object : android.hardware.display.DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = enableHighRefreshRate()
                override fun onDisplayRemoved(displayId: Int) = Unit
                override fun onDisplayChanged(displayId: Int) = enableHighRefreshRate()
            }
            displayListener = listener
            dm.registerDisplayListener(listener, null)
        }
        val appCtx = applicationContext
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { com.pronotes.app.audio.VoiceModelManager.refresh(appCtx) }
        }
        if (savedInstanceState == null || intent.action in setOf(Intent.ACTION_VIEW, Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
            handleIntent(intent)
        }
        UpdateCheckReceiver.schedule(this, SettingsStore.get(this).settings.value.updateReminders)
        // Clean only obsolete/old update APKs; never delete a newer downloaded update waiting to install.
        if (savedInstanceState == null) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { com.pronotes.app.data.Updater.cleanupObsoleteUpdates(appCtx) }
            }
            lifecycleScope.launch {
                com.pronotes.app.support.CrashReporter.processPendingOnStartup(appCtx)
            }
        }
        setContent {
            ProNotesTheme {
                val rootTrackerMod = androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .onSizeChanged { com.pronotes.app.ui.WindowAnchorTracker.windowSize = it }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Press) {
                                    event.changes.firstOrNull()?.position?.let { pos ->
                                        com.pronotes.app.ui.WindowAnchorTracker.lastTapWindow = pos
                                    }
                                }
                            }
                        }
                    }

                // A Surface gives every screen the right text colour in light and dark mode.
                androidx.compose.material3.Surface(
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    modifier = rootTrackerMod,
                ) {
                    androidx.compose.foundation.layout.Box(
                        androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(com.pronotes.app.ui.workspaceBackground()),
                    ) {
                        val nav = rememberNavController()
                        val craftRoute by nav.currentBackStackEntryAsState()
                        val activeRoute = craftRoute?.destination?.route.orEmpty()
                        val inDocumentView = activeRoute.startsWith("editor/") || activeRoute.startsWith("reader/")
                        com.pronotes.app.ui.WorkspaceBackdropWallpaper(
                            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                            paused = inDocumentView,
                        )
                        com.pronotes.app.ui.UpdateDialogHost()
                        com.pronotes.app.support.CrashReportDialogHost()
                        val settingsStore = androidx.compose.runtime.remember { SettingsStore.get(this@MainActivity) }
                        val initialDestination = androidx.compose.runtime.remember {
                            val s = settingsStore.settings.value
                            if (!s.openWhereYouLeft) {
                                "library"
                            } else {
                                when (s.lastScreenRoute) {
                                    "settings" -> "settings"
                                    "editor" -> {
                                        val id = s.lastNotebookId
                                        val exists = id.isNotBlank() && com.pronotes.app.data.Repository.get(this@MainActivity)
                                            .library.value.notebooks.any { it.id == id && it.deletedAt == null }
                                        if (exists) "editor/$id" else "library"
                                    }
                                    else -> "library"
                                }
                            }
                        }
                        androidx.compose.runtime.DisposableEffect(nav) {
                            val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, destination, arguments ->
                                enableHighRefreshRate()
                                when (destination.route) {
                                    "library" -> settingsStore.update { it.copy(lastScreenRoute = "library", lastNotebookId = "") }
                                    "settings" -> settingsStore.update { it.copy(lastScreenRoute = "settings") }
                                    "editor/{id}" -> {
                                        val id = arguments?.getString("id").orEmpty()
                                        if (id.isNotBlank()) {
                                            settingsStore.update { it.copy(lastScreenRoute = "editor", lastNotebookId = id) }
                                        }
                                    }
                                }
                            }
                            nav.addOnDestinationChangedListener(listener)
                            onDispose { nav.removeOnDestinationChangedListener(listener) }
                        }
                        val reduceMotion = com.pronotes.app.ui.LocalReduceMotion.current
                        val reduceEffects = com.pronotes.app.ui.LocalReduceEffects.current
                        val perfMode = com.pronotes.app.ui.LocalPerformanceMode.current
                        val motionStyle = com.pronotes.app.ui.LocalMotionStyle.current
                        val expressive = com.pronotes.app.ui.LocalMaterial3Expressive.current
                        val openSettings: () -> Unit = {
                            if (nav.currentDestination?.route != "settings") nav.navigate("settings") { launchSingleTop = true }
                        }
                        var resumePending by androidx.compose.runtime.saveable.rememberSaveable {
                            androidx.compose.runtime.mutableStateOf(savedInstanceState == null)
                        }
                        androidx.compose.runtime.LaunchedEffect(widgetAction) {
                            if (resumePending) {
                                resumePending = false
                                if (widgetAction.isEmpty() && pendingImport == null && initialDestination != "library") {
                                    runCatching { nav.navigate(initialDestination) { launchSingleTop = true } }
                                }
                            }
                            if (widgetAction.isNotEmpty()) {
                                val repo = com.pronotes.app.data.Repository.get(this@MainActivity)
                                val id = when (widgetAction) {
                                    "resume_notebook" -> repo.library.value.notebooks.filter { it.deletedAt == null }.maxByOrNull { it.opened }?.id
                                    "quick_note" -> repo.createNotebook("Quick note", null, 0xFF007C79.toInt(),
                                        SettingsStore.get(this@MainActivity).settings.value.defaultPaper)
                                    else -> repo.library.value.notebooks.firstOrNull {
                                        widgetAction == "notebook/" + it.id && it.deletedAt == null
                                    }?.id
                                }
                                runCatching {
                                    nav.popBackStack("library", false)
                                    if (id != null) nav.navigate("editor/$id") { launchSingleTop = true }
                                }
                                widgetAction = ""
                            }
                        }
                        val rootSettingsSlice by androidx.compose.runtime.remember(settingsStore) {
                            settingsStore.select { s ->
                                RootSettingsSlice(
                                    screenRefreshRate = s.screenRefreshRate,
                                    proCraftEnabled = s.proCraftEnabled,
                                    onboardingDone = s.onboardingDone,
                                    featureGuideSeen = s.featureGuideSeen,
                                    lastSeenVersionCode = s.lastSeenVersionCode,
                                )
                            }
                        }.collectAsStateWithLifecycle(
                            initialValue = androidx.compose.runtime.remember(settingsStore) {
                                val s = settingsStore.settings.value
                                RootSettingsSlice(
                                    screenRefreshRate = s.screenRefreshRate,
                                    proCraftEnabled = s.proCraftEnabled,
                                    onboardingDone = s.onboardingDone,
                                    featureGuideSeen = s.featureGuideSeen,
                                    lastSeenVersionCode = s.lastSeenVersionCode,
                                )
                            },
                        )
                        val refreshRatePref = rootSettingsSlice.screenRefreshRate
                        val proCraftEnabled = rootSettingsSlice.proCraftEnabled
                        val onboardingDone = rootSettingsSlice.onboardingDone
                        val featureGuideSeen = rootSettingsSlice.featureGuideSeen
                        val lastSeenVersionCode = rootSettingsSlice.lastSeenVersionCode
                        val composeRootView = androidx.compose.ui.platform.LocalView.current
                        androidx.compose.runtime.LaunchedEffect(refreshRatePref, composeRootView) {
                            enableHighRefreshRate(refreshRatePref)
                            com.pronotes.app.ui.DisplayRefreshController.boostViewTree(composeRootView, refreshRatePref)
                        }
                        var dismissingWelcome by androidx.compose.runtime.remember { mutableStateOf(false) }
                        val showPostUpdateWelcome = lastSeenVersionCode < BuildConfig.VERSION_CODE || dismissingWelcome
                        val welcomeBlur by androidx.compose.animation.core.animateDpAsState(
                            targetValue = if (showPostUpdateWelcome && !dismissingWelcome) 28.dp else 0.dp,
                            animationSpec = androidx.compose.animation.core.tween(420),
                            label = "welcomeBlur",
                        )
                        androidx.compose.runtime.LaunchedEffect(dismissingWelcome) {
                            if (dismissingWelcome) {
                                kotlinx.coroutines.delay(420)
                                settingsStore.update { it.copy(lastSeenVersionCode = BuildConfig.VERSION_CODE) }
                                dismissingWelcome = false
                            }
                        }

                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (welcomeBlur > 0.dp) Modifier.blur(welcomeBlur) else Modifier,
                                ),
                        ) {
                            com.pronotes.app.ui.ProCraftWorkspace(activeRoute, proCraftEnabled) {
                            @OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
                            androidx.compose.animation.SharedTransitionLayout {
                            androidx.compose.runtime.CompositionLocalProvider(
                                com.pronotes.app.ui.LocalSharedTransitionScope provides this,
                            ) {
                                NavHost(
                                    navController = nav,
                                    startDestination = "library",
                                    enterTransition = { com.pronotes.app.ui.ProMotion.screenEnter(reduceMotion, perfMode, motionStyle, expressive) },
                                    exitTransition = { com.pronotes.app.ui.ProMotion.screenExit(reduceMotion, perfMode, motionStyle, expressive) },
                                    popEnterTransition = { com.pronotes.app.ui.ProMotion.screenPopEnter(reduceMotion, perfMode, motionStyle, expressive) },
                                    popExitTransition = { com.pronotes.app.ui.ProMotion.screenPopExit(reduceMotion, perfMode, motionStyle, expressive) },
                                ) {
                                    composable("support") {
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            com.pronotes.app.support.SupportScreen(onBack = { nav.popBackStack() })
                                        }
                                    }
                                    composable(
                                        route = "library",
                                        exitTransition = {
                                            val target = targetState.destination.route.orEmpty()
                                            if (target.startsWith("editor/") || target.startsWith("reader/")) {
                                                com.pronotes.app.ui.ProMotion.libraryToDocumentExit(
                                                    reduceMotion,
                                                    reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                )
                                            } else {
                                                com.pronotes.app.ui.ProMotion.screenExit(reduceMotion, perfMode, motionStyle, expressive)
                                            }
                                        },
                                        popEnterTransition = {
                                            val initial = initialState.destination.route.orEmpty()
                                            if (initial.startsWith("editor/") || initial.startsWith("reader/")) {
                                                com.pronotes.app.ui.ProMotion.libraryFromDocumentPopEnter(
                                                    reduceMotion,
                                                    reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                    perfMode,
                                                    motionStyle,
                                                )
                                            } else {
                                                com.pronotes.app.ui.ProMotion.screenPopEnter(reduceMotion, perfMode, motionStyle, expressive)
                                            }
                                        },
                                    ) {
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            LibraryScreen(
                                                onOpen = { id -> nav.navigate("editor/$id") },
                                                onSettings = openSettings,
                                                pendingImport = pendingImport,
                                                onImportConsumed = { pendingImport = null },
                                                onSupport = { nav.navigate("support") },
                                                onOpenBookReader = { nav.navigate("books") { launchSingleTop = true } },
                                            )
                                        }
                                    }
                                    composable(
                                        route = "books",
                                        exitTransition = {
                                            if (targetState.destination.route.orEmpty().startsWith("reader/")) {
                                                com.pronotes.app.ui.ProMotion.libraryToDocumentExit(
                                                    reduceMotion,
                                                    reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                )
                                            } else {
                                                com.pronotes.app.ui.ProMotion.screenExit(reduceMotion, perfMode, motionStyle, expressive)
                                            }
                                        },
                                        popEnterTransition = {
                                            if (initialState.destination.route.orEmpty().startsWith("reader/")) {
                                                com.pronotes.app.ui.ProMotion.libraryFromDocumentPopEnter(
                                                    reduceMotion,
                                                    reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                    perfMode,
                                                    motionStyle,
                                                )
                                            } else {
                                                com.pronotes.app.ui.ProMotion.screenPopEnter(reduceMotion, perfMode, motionStyle, expressive)
                                            }
                                        },
                                    ) {
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            BookReaderHubScreen(
                                                onOpenBook = { id -> nav.navigate("reader/$id") },
                                                onBackToLibrary = { nav.popBackStack("library", inclusive = false) },
                                                onSettings = openSettings,
                                            )
                                        }
                                    }
                                    composable(
                                        route = "reader/{id}",
                                        enterTransition = {
                                            com.pronotes.app.ui.ProMotion.documentEnter(
                                                reduceMotion,
                                                reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                perfMode,
                                                motionStyle,
                                            )
                                        },
                                        popExitTransition = {
                                            com.pronotes.app.ui.ProMotion.documentPopExit(
                                                reduceMotion,
                                                reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                            )
                                        },
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            BookReaderScreen(
                                                bookId = id,
                                                onBack = { nav.popBackStack() },
                                            )
                                        }
                                    }
                                    composable(
                                        route = "editor/{id}",
                                        enterTransition = {
                                            com.pronotes.app.ui.ProMotion.documentEnter(
                                                reduceMotion,
                                                reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                                perfMode,
                                                motionStyle,
                                            )
                                        },
                                        popExitTransition = {
                                            com.pronotes.app.ui.ProMotion.documentPopExit(
                                                reduceMotion,
                                                reduceEffects || perfMode == com.pronotes.app.data.PerformanceMode.MAXIMUM,
                                            )
                                        },
                                    ) { entry ->
                                        val id = entry.arguments?.getString("id") ?: return@composable
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            EditorScreen(
                                                noteId = id,
                                                onBack = { nav.popBackStack("library", inclusive = false) },
                                                onOpenSettings = openSettings,
                                                onSwitchNote = { other -> nav.navigate("editor/$other") { popUpTo("library") } },
                                            )
                                        }
                                    }
                                    composable("settings") {
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            com.pronotes.app.ui.LocalAnimatedVisibilityScope provides this,
                                        ) {
                                            SettingsScreen(
                                                onBack = { nav.popBackStack() },
                                                onSupport = { nav.navigate("support") },
                                                onOpenGuide = { nav.navigate("guide") { launchSingleTop = true } },
                                            )
                                        }
                                    }
                                    composable("guide") {
                                        com.pronotes.app.ui.FeatureGuideScreen(
                                            isBeginnerFlow = false,
                                            onFinish = {
                                                settingsStore.update { it.copy(featureGuideSeen = true) }
                                                nav.popBackStack()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        }
                        }

                        if (!onboardingDone && !showPostUpdateWelcome) {
                            val onboardingSettings by androidx.compose.runtime.remember(settingsStore) {
                                settingsStore.settings
                            }.collectAsStateWithLifecycle(initialValue = settingsStore.settings.value)
                            com.pronotes.app.ui.AppDialog(
                                onDismissRequest = {
                                    settingsStore.update {
                                        it.copy(onboardingDone = true, lastSeenVersionCode = BuildConfig.VERSION_CODE)
                                    }
                                },
                                title = { androidx.compose.material3.Text("Welcome to ProNotes") },
                                confirmButton = {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            settingsStore.update {
                                                it.copy(onboardingDone = true, lastSeenVersionCode = BuildConfig.VERSION_CODE)
                                            }
                                        },
                                    ) {
                                        androidx.compose.material3.Text("Continue to Guide")
                                    }
                                },
                                text = {
                                    androidx.compose.foundation.layout.Column(
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                                    ) {
                                        androidx.compose.material3.Text(
                                            "Pick your workspace look before you start writing:",
                                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        androidx.compose.foundation.layout.Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        ) {
                                            androidx.compose.material3.Text(
                                                "Material 3 Expressive",
                                                modifier = Modifier.weight(1f),
                                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            )
                                            com.pronotes.app.ui.AppToggle(
                                                checked = onboardingSettings.material3ExpressiveExperimental,
                                                onCheckedChange = { v -> settingsStore.update { it.copy(material3ExpressiveExperimental = v) } },
                                            )
                                        }
                                        androidx.compose.foundation.layout.Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        ) {
                                            androidx.compose.material3.Text(
                                                "Minimal Dark Mode",
                                                modifier = Modifier.weight(1f),
                                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            )
                                            com.pronotes.app.ui.AppToggle(
                                                checked = onboardingSettings.uiColorScheme == com.pronotes.app.data.UiColorScheme.MINIMAL_DARK,
                                                onCheckedChange = { v ->
                                                    settingsStore.update {
                                                        it.copy(
                                                            uiColorScheme = if (v) com.pronotes.app.data.UiColorScheme.MINIMAL_DARK else com.pronotes.app.data.UiColorScheme.SLATE_STUDIO,
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                        androidx.compose.foundation.layout.Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        ) {
                                            androidx.compose.material3.Text(
                                                "Stylus-only drawing",
                                                modifier = Modifier.weight(1f),
                                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            )
                                            com.pronotes.app.ui.AppToggle(
                                                checked = onboardingSettings.stylusOnly,
                                                onCheckedChange = { v -> settingsStore.update { it.copy(stylusOnly = v) } },
                                            )
                                        }
                                    }
                                },
                            )
                        } else if (onboardingDone && !featureGuideSeen && !showPostUpdateWelcome) {
                            com.pronotes.app.ui.FeatureGuideScreen(
                                isBeginnerFlow = true,
                                onFinish = {
                                    settingsStore.update { it.copy(featureGuideSeen = true) }
                                },
                            )
                        } else if (showPostUpdateWelcome) {
                            val reduceWelcomeMotion = com.pronotes.app.ui.LocalReduceMotion.current
                            val wavePhaseState = if (reduceWelcomeMotion) {
                                null
                            } else {
                                val waveTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "welcomeWave")
                                waveTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = (Math.PI * 2.0).toFloat(),
                                    animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                        animation = androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing),
                                    ),
                                    label = "welcomeWavePhase",
                                )
                            }
                            val overlayAlphaState = androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (dismissingWelcome) 0f else 1f,
                                animationSpec = if (reduceWelcomeMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(420),
                                label = "welcomeAlpha",
                            )
                            val overlayScaleState = androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (dismissingWelcome) 1.08f else 1f,
                                animationSpec = if (reduceWelcomeMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(420),
                                label = "welcomeScale",
                            )
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = overlayAlphaState.value
                                    }
                                    .background(
                                        androidx.compose.material3.MaterialTheme.colorScheme.background.copy(alpha = 0.36f),
                                    )
                                    .pointerInput(Unit) {},
                                contentAlignment = androidx.compose.ui.Alignment.Center,
                            ) {
                                com.pronotes.app.ui.AiParticlesOverlay(
                                    modifier = Modifier.fillMaxSize(),
                                    intensity = 0.65f,
                                )
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp)
                                        .graphicsLayer {
                                            val sc = overlayScaleState.value
                                            scaleX = sc
                                            scaleY = sc
                                        },
                                ) {
                                    val welcomeWord = "Welcome"
                                    androidx.compose.foundation.layout.Row(
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        welcomeWord.forEachIndexed { idx, ch ->
                                            androidx.compose.material3.Text(
                                                text = ch.toString(),
                                                style = androidx.compose.material3.MaterialTheme.typography.displayLarge.copy(
                                                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                                ),
                                                color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.graphicsLayer {
                                                    val phase = wavePhaseState?.value ?: 0f
                                                    translationY = kotlin.math.sin(phase + idx * 0.55f).toFloat() * 8f
                                                },
                                            )
                                        }
                                    }
                                    androidx.compose.material3.Text(
                                        text = "ProNotes v${BuildConfig.VERSION_NAME}",
                                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                    )
                                    androidx.compose.foundation.layout.Spacer(
                                        modifier = Modifier.size(12.dp),
                                    )
                                    androidx.compose.material3.FilledIconButton(
                                        onClick = {
                                            if (!dismissingWelcome) dismissingWelcome = true
                                        },
                                        modifier = Modifier.size(64.dp),
                                    ) {
                                        androidx.compose.material3.Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Enter ProNotes",
                                            modifier = Modifier.size(28.dp),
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

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
        com.pronotes.app.data.LiveActivityManager.onAppForeground(this)
        com.pronotes.app.data.Updater.resumeIfWaiting(this)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            com.pronotes.app.data.LiveActivityManager.onAppBackground(this)
        }
    }

    override fun onDestroy() {
        displayListener?.let {
            runCatching { getSystemService(android.hardware.display.DisplayManager::class.java)?.unregisterDisplayListener(it) }
        }
        displayListener = null
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        com.pronotes.app.data.MemoryTrimRegistry.dispatch(level)
    }

    @Suppress("DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        com.pronotes.app.data.MemoryTrimRegistry.dispatch(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            "open_notebook" -> widgetAction = "notebook/" + intent.getStringExtra("notebookId").orEmpty()
            "open_library", "resume_notebook", "quick_note" -> widgetAction = intent.action.orEmpty()
            Intent.ACTION_VIEW -> intent.data?.let { uri ->
                    pendingImport = PendingImport(uris = listOf(uri))
            }
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                val stream = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                val sharedTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                when {
                    stream != null -> pendingImport = PendingImport(uris = listOf(stream), title = sharedTitle)
                    !sharedText.isNullOrBlank() -> pendingImport = PendingImport(text = sharedText, title = sharedTitle)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val list = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                if (list.isNotEmpty()) pendingImport = PendingImport(uris = list)
            }
        }
    }
}
