package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.configureAppCheck
import com.example.model.AppScreen
import com.example.ui.components.PortraitInspectorOverlay
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.RoleFrameTheme
import com.example.viewmodel.RoleFrameViewModel
import com.example.viewmodel.UiToastEvent

class MainActivity : ComponentActivity() {

    private val viewModel: RoleFrameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            RoleFrameTheme {
                RoleFrameApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun RoleFrameApp(viewModel: RoleFrameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiToastEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val inspectedSlot = uiState.inspectedSlotIndex?.let { uiState.slots.getOrNull(it) }
    if (inspectedSlot != null) {
        BackHandler { viewModel.closeInspector() }
    }

    val showChrome = uiState.currentScreen != AppScreen.Results && inspectedSlot == null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        NavigationBarItem(
                            selected = uiState.currentScreen == AppScreen.Studio,
                            onClick = { viewModel.navigateTo(AppScreen.Studio) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.currentScreen == AppScreen.Studio) {
                                        Icons.Rounded.AutoAwesome
                                    } else {
                                        Icons.Outlined.AutoAwesome
                                    },
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_studio_tab")
                        )
                        NavigationBarItem(
                            selected = uiState.currentScreen == AppScreen.Archive,
                            onClick = { viewModel.navigateTo(AppScreen.Archive) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.currentScreen == AppScreen.Archive) {
                                        Icons.Rounded.PhotoLibrary
                                    } else {
                                        Icons.Outlined.PhotoLibrary
                                    },
                                    contentDescription = stringResource(R.string.nav_archive)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_archive)) },
                            colors = navColors,
                            modifier = Modifier.testTag("nav_archive_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showChrome && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            NavigationRailItem(
                                selected = uiState.currentScreen == AppScreen.Studio,
                                onClick = { viewModel.navigateTo(AppScreen.Studio) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.nav_studio)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_studio)) }
                            )
                            NavigationRailItem(
                                selected = uiState.currentScreen == AppScreen.Archive,
                                onClick = { viewModel.navigateTo(AppScreen.Archive) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = stringResource(R.string.nav_archive)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_archive)) }
                            )
                        }
                    }

                    Crossfade(
                        targetState = uiState.currentScreen,
                        modifier = Modifier.weight(1f),
                        label = "screen_crossfade"
                    ) { screen ->
                        when (screen) {
                            AppScreen.Studio -> StudioScreen(
                                uiState = uiState,
                                onPhotoSelected = viewModel::onPhotoSelected,
                                onSelectPack = viewModel::selectPack,
                                onToggleCustomize = viewModel::toggleCustomizeSheet,
                                onToggleProfession = viewModel::toggleProfessionSelection,
                                onGenerate = viewModel::startGeneration
                            )

                            AppScreen.Results -> ResultsScreen(
                                uiState = uiState,
                                onBack = { viewModel.navigateBack() },
                                onInspect = viewModel::openInspector,
                                onSaveSingle = viewModel::saveSlotToGallery,
                                onShareSingle = viewModel::shareSlot,
                                onRetrySingle = viewModel::retrySlot,
                                onSaveAll = viewModel::saveAllToGallery,
                                onShareCollage = viewModel::shareFivePackCollage,
                                onRegenerateAll = viewModel::startGeneration
                            )

                            AppScreen.Archive -> ArchiveScreen(
                                collections = uiState.archive,
                                onOpenCollection = viewModel::openArchivedCollection,
                                onShareCollage = viewModel::shareArchivedCollage,
                                onDeleteCollection = viewModel::deleteArchivedCollection,
                                onGoToStudio = { viewModel.navigateTo(AppScreen.Studio) }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = inspectedSlot != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val slot = inspectedSlot
            val idx = uiState.inspectedSlotIndex
            if (slot != null && idx != null) {
                PortraitInspectorOverlay(
                    slot = slot,
                    originalBitmap = uiState.sourceBitmap,
                    onDismiss = viewModel::closeInspector,
                    onSave = { viewModel.saveSlotToGallery(idx) },
                    onShare = { viewModel.shareSlot(idx) },
                    onRecreate = {
                        viewModel.closeInspector()
                        viewModel.retrySlot(idx)
                    }
                )
            }
        }
    }
}
