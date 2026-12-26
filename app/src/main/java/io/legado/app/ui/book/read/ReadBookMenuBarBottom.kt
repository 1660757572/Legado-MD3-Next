package io.legado.app.ui.book.read

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import io.legado.app.R
import io.legado.app.ui.animation.mochiFollowPress
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppVerticalSlider
import kotlinx.coroutines.flow.StateFlow
import ui.feice.mochi.effect.glow.mochiPressGlow
import ui.feice.mochi.effect.glow.rememberMochiGlowState
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
internal fun MenuBottomBar(
    state: ReadBookUiState,
    eyeProtectionEnabled: Boolean,
    colors: ReadMenuColors,
    onIntent: (ReadBookIntent) -> Unit,
    context: Context,
    bottomPadding: Dp = 0.dp,
    floating: Boolean = false,
    showSliderTicks: Boolean = true,
    buttonGlassEnabled: Boolean = false,
    backdrop: Backdrop? = null,
    labelColor: Color = LegadoTheme.colorScheme.onSurface,
    progressBarBehavior: String,
    onBrightnessPreview: (Int) -> Unit,
    seekState: StateFlow<ReadSeekUiState>,
) {
    // 只在本作用域收集定位流：翻页/拖动进度条不会再把整屏拖起来重组（见 ReadSeekUiState）。
    val seek by seekState.collectAsStateWithLifecycle()
    val seekMax = seek.seekMax.coerceAtLeast(0)
    val sliderMax = seekMax.toFloat().coerceAtLeast(1f)
    var sliderValue by remember {
        mutableFloatStateOf(
            seek.seekProgress.coerceIn(0, seekMax).toFloat()
        )
    }
    var sliderDragging by remember { mutableStateOf(false) }
    var previewPageIndex by remember { mutableIntStateOf(seek.seekProgress.coerceIn(0, seekMax)) }
    // 胶囊行不再额外上抬：左右独立圆钮恢复 beta2 的 48dp 玻璃外径后，
    // 整行按底边对齐，胶囊与圆钮的底边才会落在同一条线上。
    val contentBottomPadding = bottomPadding
    // 底栏按钮尺寸：设置值为百分比，80%..140%，100% 为标准尺寸。
    val buttonScale = state.menuConfig.readMenuBottomBarButtonScale
        .coerceIn(80, 140) / 100f
    // 48dp 的独立圆钮和 40dp 胶囊虽然按底边对齐，但胶囊玻璃外沿比内容多出约 4dp；
    // 截图里圆钮底边仍高出一条线，这里把左右圆钮整体下移 4dp 追上胶囊下沿。
    val sideButtonYOffset = if (buttonGlassEnabled) 4.dp * buttonScale else 0.dp
    val progressCurrent = sliderValue.roundToInt().coerceIn(0, seekMax) + 1
    val progressTotal = seekMax + 1
    val progressValueDescription = stringResource(
        if (progressBarBehavior == "page") {
            R.string.a11y_read_progress_page
        } else {
            R.string.a11y_read_progress_chapter
        },
        progressCurrent,
        progressTotal,
    )

    fun commitSliderValue(value: Float) {
        val target = value.roundToInt().coerceIn(0, seekMax)
        sliderDragging = false
        sliderValue = target.toFloat()
        previewPageIndex = target
        if (progressBarBehavior == "page") {
            onIntent(ReadBookIntent.SkipToPage(target))
        } else {
            onIntent(ReadBookIntent.SeekToChapter(target))
        }
    }

    fun updateSliderValue(value: Float) {
        val coercedValue = value.coerceIn(0f, sliderMax)
        sliderDragging = true
        sliderValue = coercedValue
        if (progressBarBehavior == "page") {
            val target = coercedValue.roundToInt().coerceIn(0, seekMax)
            if (target != previewPageIndex) {
                previewPageIndex = target
                onIntent(ReadBookIntent.SkipToPage(target))
            }
        }
    }

    LaunchedEffect(seek.seekProgress, seekMax, progressBarBehavior) {
        val progress = seek.seekProgress.coerceIn(0, seekMax)
        previewPageIndex = progress
        if (progressBarBehavior == "page" || !sliderDragging) {
            sliderValue = progress.toFloat()
        }
    }

    val isMochi = LegadoTheme.composeEngine == ComposeEngine.Mochi

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
            )
            .padding(top = if (floating) 2.dp else 8.dp, bottom = contentBottomPadding)
            .animateContentSize(),
    ) {
        if (state.menuConfig.showBrightnessView == "1") {
            BrightnessBar(
                brightness = state.menuConfig.readBrightness,
                onBrightnessChange = { value ->
                    onIntent(ReadBookIntent.SetBrightness(value))
                },
                brightnessAuto = state.menuConfig.brightnessAuto,
                onToggleAuto = {
                    onIntent(ReadBookIntent.ToggleBrightnessAuto(!state.menuConfig.brightnessAuto))
                },
                onTogglePosition = {},
                vertical = false,
                colors = colors,
                menuConfig = state.menuConfig,
                backdrop = backdrop,
                buttonGlassEnabled = buttonGlassEnabled,
                glassThumbEnabled = buttonGlassEnabled,
                onBrightnessPreview = onBrightnessPreview,
            )
            Spacer(Modifier.height(4.dp))
        }

        // Seek bar row: prev + slider + next
        AnimatedVisibility(visible = state.menuConfig.readSliderMode != "1") {
            // 模式 2：保留进度条，但隐藏左右翻章按钮，滑块向两侧延伸到页边距
            val showChapterButtons = state.menuConfig.readSliderMode != "2"
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    // 隐藏翻章按钮后这行只剩一条细滑块，和上方亮度行之间显得空；
                    // 整行下移约 12dp（≈40dp 行高再多 15%），把间隙收紧到视觉合适。
                    // 悬浮底栏本身已经很紧凑，再下移会让进度条明显偏下、上方留白过大，
                    // 因此悬浮底栏下不再额外下移。
                    .offset(y = if (showChapterButtons || floating) 0.dp else 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                // 进度条两端在 16dp 对齐基础上再各缩短 2%
                val sideInset = 16.dp + (maxWidth - 32.dp).coerceAtLeast(0.dp) * 0.02f
                Row(
                    modifier = Modifier
                        // 与下方左右独立按钮共用 16dp 外边距后再各收 2%，
                        // 比按钮外侧边缘略短一点。
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .padding(horizontal = sideInset),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (showChapterButtons) {
                        Arrangement.spacedBy(8.dp)
                    } else {
                        Arrangement.Center
                    }
                ) {
                if (showChapterButtons) {
                    BottomBarGlassIconButton(
                        onClick = { onIntent(ReadBookIntent.PrevChapter) },
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        colors = colors,
                        backdrop = backdrop,
                        menuConfig = state.menuConfig,
                        glassEnabled = buttonGlassEnabled,
                        contentDescription = stringResource(R.string.previous_chapter),
                        mochiIconName = "arrow-back",
                        // 与下方左右独立圆钮同宽同高，保证两行按钮的水平中心一致
                        modifier = Modifier.size(40.dp),
                    )
                }

                ReadMenuSlider(
                    value = sliderValue.coerceIn(0f, sliderMax),
                    onValueChange = ::updateSliderValue,
                    onValueChangeFinished = {
                        commitSliderValue(sliderValue)
                    },
                    onValueCommit = ::commitSliderValue,
                    valueRange = 0f..sliderMax,
                    steps = if (progressBarBehavior == "page") {
                        (seekMax - 1).coerceAtLeast(0)
                    } else {
                        0
                    },
                    enabled = seekMax > 0,
                    backdrop = backdrop,
                    glassThumbEnabled = buttonGlassEnabled,
                    showTicks = showSliderTicks,
                    accessibilityLabel = stringResource(R.string.progress),
                    accessibilityValue = progressValueDescription,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (showChapterButtons) 8.dp else 0.dp)
                )

                if (showChapterButtons) {
                    BottomBarGlassIconButton(
                        onClick = { onIntent(ReadBookIntent.NextChapter) },
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        colors = colors,
                        backdrop = backdrop,
                        menuConfig = state.menuConfig,
                        glassEnabled = buttonGlassEnabled,
                        contentDescription = stringResource(R.string.next_chapter),
                        mochiIconName = "arrow-forward",
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
            }
        }

        // 进度条与底部按钮过近会挤压；这里从 12dp 收到 4dp，让滑块整体下移贴近按钮行。
        Spacer(Modifier.height(4.dp))

        // Tool buttons
        // isActive 是这里的快照，开关态必须进 key 列表，否则点击后高亮不刷新
        val toolButtons = remember(
            context,
            state.menuConfig.bottomBarButtons,
            state.menuConfig.readMenuCustomIcons,
            state.isLocalBook,
            state.isLocalTxt,
            state.bookSource,
            state.isReadAloudRunning,
            state.isAutoPage,
            state.translationMode,
            state.useReplaceRule,
            state.useMultiSpeaker,
            state.multiRoleCast,
            eyeProtectionEnabled,
        ) {
            loadToolButtons(
                context = context,
                state = state,
                eyeProtectionEnabled = eyeProtectionEnabled,
                onIntent = onIntent,
            )
        }
        val itemsPerRow = state.menuConfig.readMenuIconItemsPerRow
        val rowCount = state.menuConfig.readMenuIconRowCount
        val pageSize = (itemsPerRow * rowCount).coerceAtLeast(1)
        val pageCount = ceil(toolButtons.size / pageSize.toFloat()).roundToInt().coerceAtLeast(1)
        val pagerState = rememberPagerState(pageCount = { pageCount })

        val mochiCapsuleGlow = rememberMochiGlowState()

        // 按钮会随书变化（换源/下载等只对在线书显示），页数可能变少，把停留页收进合法范围
        LaunchedEffect(pageCount) {
            if (pagerState.currentPage > pageCount - 1) {
                pagerState.scrollToPage(pageCount - 1)
            }
        }

        val capsule = state.menuConfig.readMenuBottomBarCapsule
        val arrangement = state.menuConfig.readMenuBottomBarArrangement.coerceIn(0, 1)
        val leftSideButton = if (capsule) {
            loadSideToolButton(
                context = context,
                state = state,
                eyeProtectionEnabled = eyeProtectionEnabled,
                onIntent = onIntent,
                id = state.menuConfig.bottomBarLeftButton,
            )
        } else null
        val rightSideButton = if (capsule) {
            loadSideToolButton(
                context = context,
                state = state,
                eyeProtectionEnabled = eyeProtectionEnabled,
                onIntent = onIntent,
                id = state.menuConfig.bottomBarRightButton,
            )
        } else null

        Row(
            modifier = Modifier.fillMaxWidth(),
            // 底边对齐：左右圆钮是 48dp 玻璃外径、中间胶囊是 40dp，按中心对齐会让
            // 胶囊底边高出 4dp。改成底部对齐后，两者下沿重合，胶囊也自然下移 4dp。
            verticalAlignment = Alignment.Bottom,
        ) {
            leftSideButton?.let { button ->
                key("side-left", button.id) {
                    ToolButtonItem(
                        button = button,
                        state = state,
                        colors = colors,
                        backdrop = backdrop,
                        glassEnabled = buttonGlassEnabled,
                        labelColor = labelColor,
                        onIntent = onIntent,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 4.dp)
                            .offset(y = sideButtonYOffset),
                        compactSize = false,
                        sizeScale = buttonScale,
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
            val pageButtons = toolButtons.drop(page * pageSize).take(pageSize)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                val centered = arrangement == 0
                val capsuleShape = RoundedCornerShape(50)
                pageButtons.chunked(itemsPerRow).forEach { rowButtons ->
                    Row(
                        modifier = Modifier
                            .then(
                                if (capsule && centered) {
                                    Modifier.wrapContentWidth(Alignment.CenterHorizontally)
                                } else {
                                    Modifier.fillMaxWidth()
                                }
                            )
                            .then(
                                // 整条胶囊一起缩小 + 跟手：按胶囊里任意一颗，只有胶囊动，
                                // 左右独立圆钮、进度条各自按自己的形变走。
                                // 必须无条件挂（不能只在无玻璃时挂）：玻璃胶囊之前走
                                // readerMenuLiquidGlass 的 interactive，而那条路径已经明确不做形变。
                                if (capsule && isMochi) {
                                    Modifier.mochiFollowPress(scale = 0.96f, follow = 4.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (capsule && buttonGlassEnabled) {
                                    Modifier.readMenuLiquidGlass(
                                        backdrop = backdrop,
                                        colors = colors,
                                        shape = capsuleShape,
                                        useTopBarStyle = true,
                                        useLens = false,
                                        interactive = true,
                                        menuConfig = state.menuConfig,
                                    )
                                } else if (capsule) {
                                    Modifier
                                        .clip(capsuleShape)
                                        .background(
                                            LegadoTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.62f),
                                            capsuleShape,
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                // 无玻璃胶囊的降级：形变在背景外，高光在背景内，二者都覆盖整条胶囊。
                                if (capsule && isMochi && !buttonGlassEnabled) {
                                    Modifier.mochiPressGlow(mochiCapsuleGlow, capsuleShape)
                                } else {
                                    Modifier
                                }
                            )
                            // 胶囊左右两端留出和上下一致的内边距：
                            // 之前首尾图标贴着胶囊圆头，左侧看起来比上下更挤。
                            .padding(horizontal = if (capsule && centered) 6.dp else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = when {
                            centered && capsule -> Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally)
                            centered -> Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                            else -> Arrangement.SpaceBetween
                        },
                    ) {
                        rowButtons.forEach { button ->
                            // 按 id 记槽位：按钮列表随书/配置变化时，长按展开态不会错配
                            key(button.id) {
                                ToolButtonItem(
                                    button = button,
                                    state = state,
                                    colors = colors,
                                    backdrop = backdrop,
                                    glassEnabled = buttonGlassEnabled,
                                    labelColor = labelColor,
                                    onIntent = onIntent,
                                    sizeScale = buttonScale,
                                    capsuleMerged = capsule,
                                )
                            }
                        }
                    }
                }
            }
            }

            rightSideButton?.let { button ->
                key("side-right", button.id) {
                    ToolButtonItem(
                        button = button,
                        state = state,
                        colors = colors,
                        backdrop = backdrop,
                        glassEnabled = buttonGlassEnabled,
                        labelColor = labelColor,
                        onIntent = onIntent,
                        modifier = Modifier
                            .padding(start = 4.dp, end = 16.dp)
                            .offset(y = sideButtonYOffset),
                        compactSize = false,
                        sizeScale = buttonScale,
                    )
                }
            }
        }
    }
}

@Composable
private fun loadSideToolButton(
    context: Context,
    state: ReadBookUiState,
    eyeProtectionEnabled: Boolean,
    onIntent: (ReadBookIntent) -> Unit,
    id: String,
): ToolButtonDef? {
    if (id.isBlank()) return null
    val def = buildAllReadMenuActionDefs(
        context = context,
        state = state,
        eyeProtectionActive = eyeProtectionEnabled,
        onIntent = onIntent,
    )[id] ?: return null
    if (!def.applicable) return null
    return ToolButtonDef(
        id = def.id,
        icon = def.icon,
        description = def.label,
        customIconPath = state.menuConfig.readMenuCustomIcons[def.id],
        isActive = def.isActive,
        onClick = def.onClick,
        onLongClick = def.onLongClick,
        longPressMenu = def.longPressMenu,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomBarGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
    contentDescription: String? = null,
    mochiIconName: String? = null,
    modifier: Modifier = Modifier,
) {
    ReadMenuGlassIconButton(
        onClick = onClick,
        icon = icon,
        colors = colors,
        backdrop = backdrop,
        menuConfig = menuConfig,
        glassEnabled = glassEnabled,
        contentDescription = contentDescription,
        mochiIconName = mochiIconName,
        mochiWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        modifier = modifier,
    )
}

@Composable
internal fun BrightnessBar(
    brightness: Int,
    onBrightnessChange: (Int) -> Unit,
    brightnessAuto: Boolean,
    onToggleAuto: () -> Unit,
    onTogglePosition: () -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    colors: ReadMenuColors,
    menuConfig: ReadMenuConfig,
    backdrop: Backdrop? = null,
    buttonGlassEnabled: Boolean = false,
    glassThumbEnabled: Boolean = false,
    onBrightnessPreview: (Int) -> Unit,
) {
    var sliderValue by remember(vertical, buttonGlassEnabled) {
        mutableFloatStateOf(brightness.toFloat())
    }
    var sliderDragging by remember(vertical, buttonGlassEnabled) {
        mutableStateOf(false)
    }

    LaunchedEffect(brightness, brightnessAuto) {
        if (brightnessAuto) {
            sliderDragging = false
            sliderValue = brightness.toFloat()
        } else if (!sliderDragging) {
            sliderValue = brightness.toFloat()
        }
    }

    fun updateSliderValue(value: Float) {
        if (brightnessAuto) return
        sliderDragging = true
        sliderValue = value.coerceIn(0f, 100f)
        val target = value.roundToInt().coerceIn(0, 100)

        //直接先改亮度，如果在这里onBrightnessChange，会ANR
        onBrightnessPreview(target)
    }

    fun commitSliderValue(value: Float) {
        val target = value.roundToInt().coerceIn(0, 100)
        sliderDragging = false
        sliderValue = target.toFloat()
        if (brightnessAuto) return
        onBrightnessChange(target)
    }

    fun toggleAuto() {
        sliderDragging = false
        sliderValue = brightness.toFloat()
        onToggleAuto()
    }

    val brightnessValueDescription = stringResource(
        R.string.a11y_percent_value,
        sliderValue.roundToInt().coerceIn(0, 100),
    )

    if (vertical) {
        Column(
            modifier = modifier
                .width(if (buttonGlassEnabled) 64.dp else 56.dp)
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReadMenuGlassIconButton(
                onClick = ::toggleAuto,
                icon = Icons.Filled.BrightnessAuto,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                selected = brightnessAuto,
                contentDescription = stringResource(R.string.brightness_follow_system),
            )
            AppVerticalSlider(
                value = sliderValue.coerceIn(0f, 100f),
                onValueChange = { value ->
                    if (brightnessAuto) return@AppVerticalSlider
                    updateSliderValue(value)
                },
                onValueChangeFinished = {
                    commitSliderValue(sliderValue)
                },
                valueRange = 0f..100f,
                enabled = !brightnessAuto,
                height = 168.dp,
                accessibilityLabel = stringResource(R.string.brightness),
                accessibilityValue = brightnessValueDescription,
            )
            ReadMenuGlassIconButton(
                onClick = onTogglePosition,
                icon = Icons.Filled.SwapHoriz,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                contentDescription = stringResource(R.string.brightness_bar_position),
            )
        }
    } else {
        val buttonSize = if (buttonGlassEnabled) 48.dp else 40.dp
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReadMenuGlassIconButton(
                onClick = ::toggleAuto,
                icon = Icons.Filled.BrightnessAuto,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                selected = brightnessAuto,
                contentDescription = stringResource(R.string.brightness_follow_system),
            )
            ReadMenuSlider(
                value = sliderValue.coerceIn(0f, 100f),
                onValueChange = { value ->
                    if (brightnessAuto) return@ReadMenuSlider
                    updateSliderValue(value)
                },
                onValueChangeFinished = {
                    commitSliderValue(sliderValue)
                },
                onValueCommit = ::commitSliderValue,
                valueRange = 0f..100f,
                enabled = !brightnessAuto,
                backdrop = backdrop,
                glassThumbEnabled = glassThumbEnabled,
                accessibilityLabel = stringResource(R.string.brightness),
                accessibilityValue = brightnessValueDescription,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            Spacer(Modifier.width(buttonSize))
        }
    }
}
