package io.legado.app.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.constant.AppConst.appInfo
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SettingItemWithDivider
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.log.CrashLogSheet
import io.legado.app.ui.widget.components.modalBottomSheet.MarkdownSheet
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.settingItem.SettingItem
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.ui.widget.components.icon.AppIcon
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    state: AboutUiState,
    onIntent: (AboutIntent) -> Unit,
    onOpenLicenses: () -> Unit,
    onBack: () -> Unit = {},
    versionName: String = appInfo.versionName,
) {
    when (LegadoTheme.composeEngine) {
        ComposeEngine.Miuix -> {
            MiuixAboutScreen(
                state = state,
                onIntent = onIntent,
                onOpenLicenses = onOpenLicenses,
                onBack = onBack,
                versionName = versionName,
            )
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            MaterialAboutScreen(
                state = state,
                onIntent = onIntent,
                onOpenLicenses = onOpenLicenses,
                onBack = onBack,
                versionName = versionName,
            )
        }
    }

    AboutOverlays(
        state = state,
        onIntent = onIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MaterialAboutScreen(
    state: AboutUiState,
    onIntent: (AboutIntent) -> Unit,
    onOpenLicenses: () -> Unit,
    onBack: () -> Unit,
    versionName: String,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val privacyPolicyTitle = stringResource(R.string.about_privacy_policy_title)
    val licenseTitle = stringResource(R.string.about_license_title)
    val disclaimerTitle = stringResource(R.string.about_disclaimer_title)

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.about),
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        // 正文从屏幕顶部开始滚，顶栏高度只做内容内边距：Mochi 顶栏的渐进式模糊采样的是
        // 顶栏背后这块区域，正文整体被 padding 推到顶栏下方时，那里永远是纯背景。
        // 同时页面底色铺满整个内容区，手势条（小白条）后面不再露出窗口的透明区。
        val hasBackgroundImage =
            LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasBackgroundImage) Modifier
                    else Modifier.background(LegadoTheme.colorScheme.background)
                )
                .verticalScroll(rememberScrollState())
                .padding(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding(),
                )
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(120.dp)
                    .width(160.dp)
                    .align(Alignment.CenterHorizontally)
            )
            AppText(
                text = stringResource(R.string.app_name),
                style = LegadoTheme.typography.bodyLarge,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
            )
            TextCard(
                text = versionName,
                cornerRadius = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .padding(vertical = 4.dp)
            )
            AppText(
                text = stringResource(R.string.about_description),
                style = LegadoTheme.typography.bodyLarge,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
            )
            val openProjectHomepage = {
                onIntent(AboutIntent.OpenUrl("https://github.com/HapeLee/legado-with-MD3"))
            }
            val openGithub = {
                onIntent(AboutIntent.OpenUrl("https://github.com/HapeLee/legado-with-MD3"))
            }
            val checkUpdate = { onIntent(AboutIntent.CheckUpdate) }
            val projectHomepageDescription =
                stringResource(R.string.about_open_project_homepage)
            val githubDescription = stringResource(R.string.about_open_github)
            val checkUpdateDescription = stringResource(R.string.check_update)
            if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
                // Mochi：强调色 prominent 玻璃圆按钮，按下有高光/跟手并和相邻按钮融合。
                val container = LegadoTheme.colorScheme.primary
                val content = if (container.luminance() < 0.45f) Color.White else Color.Black
                val buttonColors = MochiButtonDefaults
                    .colors(MochiButtonStyle.ProminentGlass)
                    .copy(container = container, content = content)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MochiButtonGroup(spacing = 16.dp) {
                        MochiIconButton(
                            onClick = openProjectHomepage,
                            style = MochiButtonStyle.ProminentGlass,
                            colors = buttonColors,
                            size = 48.dp,
                            modifier = Modifier.semantics {
                                contentDescription = projectHomepageDescription
                            },
                        ) {
                            AppIcon(
                                painter = painterResource(R.drawable.ic_web_outline),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = content,
                            )
                        }
                        MochiIconButton(
                            onClick = openGithub,
                            style = MochiButtonStyle.ProminentGlass,
                            colors = buttonColors,
                            size = 48.dp,
                            modifier = Modifier.semantics {
                                contentDescription = githubDescription
                            },
                        ) {
                            AppIcon(
                                painter = painterResource(R.drawable.ic_github),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = content,
                            )
                        }
                        MochiIconButton(
                            onClick = checkUpdate,
                            style = MochiButtonStyle.ProminentGlass,
                            colors = buttonColors,
                            size = 48.dp,
                            modifier = Modifier.semantics {
                                contentDescription = checkUpdateDescription
                            },
                        ) {
                            AppIcon(
                                painter = painterResource(R.drawable.ic_import),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = content,
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilledTonalIconButton(onClick = openProjectHomepage) {
                        AppIcon(
                            painter = painterResource(R.drawable.ic_web_outline),
                            contentDescription = projectHomepageDescription
                        )
                    }
                    FilledTonalIconButton(onClick = openGithub) {
                        AppIcon(
                            painter = painterResource(R.drawable.ic_github),
                            contentDescription = githubDescription
                        )
                    }
                    FilledTonalIconButton(onClick = checkUpdate) {
                        AppIcon(
                            painter = painterResource(R.drawable.ic_import),
                            contentDescription = checkUpdateDescription
                        )
                    }
                }
            }

            SplicedColumnGroup(
                modifier = Modifier.padding(horizontal = 16.dp),
                title = ""
            ) {
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.contributors),
                        onClick = { onIntent(AboutIntent.OpenUrl("https://github.com/HapeLee/legado-with-MD3")) }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.privacy_policy),
                        onClick = {
                            onIntent(
                                AboutIntent.ShowMdFile(
                                    privacyPolicyTitle,
                                    "privacyPolicy.md"
                                )
                            )
                        }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.license),
                        onClick = { onIntent(AboutIntent.ShowMdFile(licenseTitle, "LICENSE.md")) }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.about_third_party_licenses),
                        onClick = onOpenLicenses,
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.disclaimer),
                        onClick = { onIntent(AboutIntent.ShowMdFile(disclaimerTitle, "disclaimer.md")) }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.crash_log),
                        onClick = { onIntent(AboutIntent.ShowCrashLogs) }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.save_log),
                        onClick = { onIntent(AboutIntent.SaveLog) }
                    )
                }
                SettingItemWithDivider {
                    SettingItem(
                        title = stringResource(R.string.create_heap_dump),
                        onClick = { onIntent(AboutIntent.CreateHeapDump) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutOverlays(
    state: AboutUiState,
    onIntent: (AboutIntent) -> Unit,
) {
    val currentSheet = state.sheet
    var renderedSheet by remember { mutableStateOf<AboutSheet>(AboutSheet.None) }
    LaunchedEffect(currentSheet) {
        if (currentSheet is AboutSheet.None) {
            delay(300)
            renderedSheet = AboutSheet.None
        } else {
            renderedSheet = currentSheet
        }
    }

    when (val sheet = renderedSheet) {
        is AboutSheet.None -> Unit
        is AboutSheet.Markdown -> MarkdownSheet(
            show = currentSheet is AboutSheet.Markdown,
            title = sheet.title,
            content = sheet.content,
            onDismissRequest = { onIntent(AboutIntent.DismissSheet) },
        )

        is AboutSheet.CrashLogs -> CrashLogSheet(
            show = currentSheet is AboutSheet.CrashLogs,
            logFiles = state.crashLogFiles,
            onDismissRequest = { onIntent(AboutIntent.DismissSheet) },
            onReadFile = { onIntent(AboutIntent.ReadCrashFile(it)) },
            onClear = { onIntent(AboutIntent.ClearCrashLogs) },
        )

        is AboutSheet.Update -> UpdateSheet(
            show = currentSheet is AboutSheet.Update,
            updateInfo = sheet.updateInfo,
            updateToVariant = state.updateToVariant,
            mode = sheet.mode,
            onDismissRequest = { onIntent(AboutIntent.DismissSheet) },
            onStartDownload = { onIntent(AboutIntent.StartDownload) },
        )
    }

    AppAlertDialog(
        show = state.dialog is AboutDialog.CheckingUpdate,
        onDismissRequest = {},
        content = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppCircularProgressIndicator()
            }
        }
    )
}
