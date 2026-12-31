package io.legado.app.ui.config.themeConfig

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.constant.EventBus
import io.legado.app.help.LauncherIconHelp
import io.legado.app.help.config.ThemeConfigStore
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.postEvent
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel
import java.io.File

@Composable
fun ThemeMainNavigationRouteScreen(
    onBackClick: () -> Unit,
    viewModel: ThemeConfigViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingNavigationDestination by remember { mutableStateOf<String?>(null) }
    val navigationIconLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val destination = pendingNavigationDestination
        pendingNavigationDestination = null
        if (uri != null && destination != null) {
            runCatching {
                val iconDir = File(context.filesDir, "nav_icons").apply { mkdirs() }
                val input = context.contentResolver.openInputStream(uri)
                val destinationFile = if (input != null) {
                    val digest = input.use(MD5Utils::md5Encode)
                    val file = File(iconDir, "$digest.png")
                    if (!file.exists()) {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            file.outputStream().use(stream::copyTo)
                        }
                    }
                    file
                } else {
                    return@runCatching
                }
                viewModel.onIntent(
                    ThemeConfigIntent.SelectNavigationIcon(
                        destination = destination,
                        path = destinationFile.absolutePath,
                    )
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                ThemeConfigEffect.ApplyDayNight -> ThemeConfigStore.applyDayNightLive()
                ThemeConfigEffect.NotifyMain -> postEvent(EventBus.NOTIFY_MAIN, true)
                is ThemeConfigEffect.ChangeLauncherIcon ->
                    LauncherIconHelp.changeIcon(effect.value)
                is ThemeConfigEffect.OpenNavigationIcon -> {
                    pendingNavigationDestination = effect.destination
                    navigationIconLauncher.launch("image/png")
                }
                is ThemeConfigEffect.ShowToast -> context.toastOnUi(effect.stringRes)
                else -> Unit
            }
        }
    }
    MainNavigationSettingsPage(
        settings = state.appShell,
        onBackClick = onBackClick,
        onSetVisible = { route, visible ->
            viewModel.onIntent(ThemeConfigIntent.SetMainDestinationVisible(route, visible))
        },
        onSetOrder = { viewModel.onIntent(ThemeConfigIntent.SetMainNavigationOrder(it)) },
        onSetDefault = { viewModel.onIntent(ThemeConfigIntent.SetDefaultHomePage(it)) },
        onRequestNavigationIcon = { viewModel.onIntent(ThemeConfigIntent.RequestNavigationIcon(it)) },
        onClearNavigationIcon = { viewModel.onIntent(ThemeConfigIntent.SelectNavigationIcon(it, "")) },
        onSetLabelVisibilityMode = { viewModel.onIntent(ThemeConfigIntent.SetLabelVisibilityMode(it)) },
        onSetMochiSelectedLabelLayout = {
            viewModel.onIntent(ThemeConfigIntent.SetMochiSelectedLabelLayout(it))
        },
        onSetMochiNavBarHeight = {
            viewModel.onIntent(ThemeConfigIntent.SetMochiNavBarHeight(it))
        },
    )
}

@Composable
fun ThemeTopBottomBarRouteScreen(
    onBackClick: () -> Unit,
    viewModel: ThemeConfigViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                ThemeConfigEffect.ApplyDayNight -> ThemeConfigStore.applyDayNightLive()
                ThemeConfigEffect.NotifyMain -> postEvent(EventBus.NOTIFY_MAIN, true)
                is ThemeConfigEffect.ChangeLauncherIcon ->
                    LauncherIconHelp.changeIcon(effect.value)
                is ThemeConfigEffect.ShowToast -> context.toastOnUi(effect.stringRes)
                else -> Unit
            }
        }
    }
    TopBottomBarSettingsPage(
        appShell = state.appShell,
        theme = state.theme,
        isMiuixEngine = ThemeResolver.resolveComposeEngine(state.appShell.composeEngine) == ComposeEngine.Miuix,
        onBackClick = onBackClick,
        onIntent = viewModel::onIntent,
    )
}
