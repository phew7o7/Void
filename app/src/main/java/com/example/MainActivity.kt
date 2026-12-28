package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.navigation.AppNavigation
import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.ProvideHorrorEngine
import com.example.core.ui.horror.anomaly.AnomalyManager
import com.example.core.ui.horror.discovery.ArchiveReaderDialog
import com.example.core.ui.horror.discovery.Discovery
import com.example.core.ui.horror.discovery.LocalDiscoveryRepository
import com.example.core.ui.horror.discovery.VoidDiscoveryBanner
import com.example.core.ui.theme.VoidTheme
import com.example.core.util.NotificationChannelHelper
import com.example.data.fcm.VoidFirebaseMessagingService
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ThemePreferences
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    companion object {
        private const val KEY_PENDING_DEEP_LINK = "pending_deep_link"
    }

    private val deepLinkFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        NotificationChannelHelper.createNotificationChannel(this)
        deepLinkFlow.value = savedInstanceState?.getString(KEY_PENDING_DEEP_LINK)
        handleIntent(intent)

        setContent {
            val deepLinkDestination by deepLinkFlow.collectAsStateWithLifecycle()
            val themePreferences = remember { ThemePreferences.getInstance(applicationContext) }
            val themeSettings by themePreferences.themeState.collectAsStateWithLifecycle()

            val horrorPreferences = remember { HorrorPreferences.getInstance(applicationContext) }
            val horrorLevel by horrorPreferences.horrorLevel.collectAsStateWithLifecycle()
            val horrorEngine = remember { HorrorEngine(horrorPreferences) }

            val coroutineScope = rememberCoroutineScope()
            val discoveryRepository = remember { LocalDiscoveryRepository.getInstance(applicationContext) }
            val anomalyManager = remember { AnomalyManager(horrorEngine, discoveryRepository, coroutineScope) }
            val latestDiscovery by anomalyManager.latestDiscovery.collectAsStateWithLifecycle()
            var activeReadingDiscovery by remember { mutableStateOf<Discovery?>(null) }

            androidx.compose.runtime.LaunchedEffect(horrorLevel) {
                horrorEngine.updateLevel(horrorLevel)
            }

            val customTheme = remember(themeSettings.customThemeJson) {
                themeSettings.customThemeJson?.let { com.example.feature.customization.model.VoidCustomTheme.fromJson(it) }
            }
            val customColorScheme = remember(customTheme) {
                customTheme?.toVoidColorScheme()
            }

            ProvideHorrorEngine(engine = horrorEngine, anomalyManager = anomalyManager) {
                VoidTheme(
                    visualTheme = themeSettings.visualTheme,
                    accent = themeSettings.accent,
                    motionLevel = themeSettings.motionLevel,
                    layoutDensity = themeSettings.layoutDensity,
                    glassOpacity = themeSettings.glassOpacity,
                    borderIntensity = themeSettings.borderIntensity,
                    atmosphereIntensity = themeSettings.atmosphereIntensity,
                    customColorScheme = customColorScheme,
                    enableEnvironmentalBackdrop = true
                ) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        modifier = Modifier.fillMaxSize()
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppNavigation(
                                deepLinkDestination = deepLinkDestination,
                                onDeepLinkConsumed = { deepLinkFlow.value = null },
                                modifier = Modifier.padding(innerPadding)
                            )

                            // Restrained ARG Discovery Banner
                            VoidDiscoveryBanner(
                                discovery = latestDiscovery,
                                onDismiss = { anomalyManager.dismissLatestDiscovery() },
                                onClick = {
                                    activeReadingDiscovery = latestDiscovery
                                    anomalyManager.dismissLatestDiscovery()
                                },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                            )

                            // Archive Lore Reader Modal
                            activeReadingDiscovery?.let { disc ->
                                ArchiveReaderDialog(
                                    discovery = disc,
                                    onDismiss = { activeReadingDiscovery = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        deepLinkFlow.value?.let { pending ->
            outState.putString(KEY_PENDING_DEEP_LINK, pending)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(VoidFirebaseMessagingService.EXTRA_DESTINATION)
        if (!destination.isNullOrBlank()) {
            deepLinkFlow.value = destination
            intent.removeExtra(VoidFirebaseMessagingService.EXTRA_DESTINATION)
        }
    }
}

