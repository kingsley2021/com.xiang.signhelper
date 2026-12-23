package com.xiang.signhelper.ui.screen.about

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.xiang.signhelper.BuildConfig
import com.xiang.signhelper.R
import com.xiang.signhelper.ui.component.LocalEnableBlur
import com.xiang.signhelper.ui.component.PageScaffold
import com.xiang.signhelper.ui.component.cardPadding
import com.xiang.signhelper.ui.component.pageScroll
import com.xiang.signhelper.ui.effect.AboutBackground
import com.xiang.signhelper.ui.effect.logoBlendColors
import com.xiang.signhelper.ui.liquid.isInDarkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 固定标识区与滚动卡片共用一套测量值，顶栏透明度跟随标识区的滚动进度。 */
@Composable
fun AboutScreen(bottomPadding: Dp = 0.dp) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    // 原作者 xihan 的发布页/仓库暂时无从确认，点它时给一句说明而不是假装有链接。
    val unknownAuthorLinkHint = stringResource(R.string.about_credit_xihan_unknown)
    val listState = rememberLazyListState()
    var headerHeightPx by remember { mutableIntStateOf(0) }

    // 进度 = 已滚过的距离 / 标识块高度。用实测高度，不是固定值。
    val headerProgress by remember {
        derivedStateOf {
            when {
                headerHeightPx <= 0 -> 0f
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset.toFloat() / headerHeightPx).coerceIn(0f, 1f)
            }
        }
    }

    // 名称采样动态背景，顶栏单独采样整页。
    val backdrop = rememberLayerBackdrop()
    val isDark = isInDarkTheme()
    val aboutBlur = AboutBlur(
        backdrop = backdrop,
        logoColors = logoBlendColors(isDark),
        active = LocalEnableBlur.current && isRuntimeShaderSupported(),
    )

    // 顶栏使用 PageScaffold 的独立背板，动态背景只为标识和卡片提供采样。
    PageScaffold(
        titleRes = R.string.page_about,
        bottomPadding = bottomPadding,
        headerProgress = { headerProgress },
    ) { innerPadding, scrollBehavior ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val contentHeight = (maxHeight - innerPadding.calculateTopPadding() -
                innerPadding.calculateBottomPadding()).coerceAtLeast(0.dp)
            // 全页动效，作为列表的兄弟节点铺在后面
            if (aboutBlur.active) AboutBackground(
                progress = headerProgress,
                backdrop = backdrop,
                modifier = Modifier.fillMaxSize(),
            )

            // 钉住的标识块：画在列表之前，所以会被列表盖住
            AboutHeader(
                progress = headerProgress,
                contentPadding = innerPadding,
                blur = aboutBlur,
                onHeightChanged = { headerHeightPx = it },
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .pageScroll(scrollBehavior),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(0.dp),
                overscrollEffect = null,
            ) {
                // 给钉住的标识块留位，列表内容才会从它下面开始、滚动时盖上去
                item {
                    Spacer(Modifier.height(with(LocalDensity.current) { headerHeightPx.toDp() }))
                }

                // 卡片较少时补足视口，横屏或大字体下允许内容自然超过一屏。
                item(key = "about-content") {
                    val cardColors = GlassCardDefaults.colors(
                        color = if (aboutBlur.active) GlassCardDefaults.color() else MiuixTheme.colorScheme.surfaceContainer,
                    )
                    Column(Modifier.fillMaxWidth().heightIn(min = contentHeight)) {
                        // 构建时间。版本号已经在标识区里，这里不重复。
                        GlassCard(modifier = Modifier.cardPadding(), colors = cardColors) {
                            ArrowPreference(
                                title = stringResource(R.string.about_build_time),
                                summary = buildTime(),
                                enabled = false,
                            )
                        }

                        SmallTitle(text = stringResource(R.string.about_author))

                        // 作者只有一个人 —— 这个项目没有别的参与者。
                        GlassCard(modifier = Modifier.cardPadding(), colors = cardColors) {
                            ArrowPreference(
                                title = stringResource(R.string.about_author_name),
                                summary = stringResource(R.string.about_role_author),
                                startAction = { AuthorAvatar(R.drawable.avatar_xiangfa) },
                                onClick = { uriHandler.openUri(AUTHOR_URL) },
                            )
                        }

                        SmallTitle(text = stringResource(R.string.about_thanks))

                        GlassCard(modifier = Modifier.cardPadding(), colors = cardColors) {
                            ACKNOWLEDGEMENTS.forEach { entry ->
                                val url = entry.url
                                ArrowPreference(
                                    title = stringResource(entry.title),
                                    onClick = {
                                        if (url != null) {
                                            uriHandler.openUri(url)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                unknownAuthorLinkHint,
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

            }
        }
    }
}

/**
 * 钉住的标识块：图标 + 应用名 + 版本号，按区间依次淡出。
 */
@Composable
private fun AboutHeader(
    progress: Float,
    contentPadding: PaddingValues,
    blur: AboutBlur,
    onHeightChanged: (Int) -> Unit,
) {
    val context = LocalContext.current
    val icon = remember(context) {
        runCatching {
            context.packageManager
                .getApplicationIcon(context.packageName)
                .toBitmap(ICON_PX, ICON_PX)
                .asImageBitmap()
        }.getOrNull()
    }

    val gap = with(LocalDensity.current) { HEADER_GAP.toPx() }
    var versionHeight by remember { mutableIntStateOf(0) }
    var nameHeight by remember { mutableIntStateOf(0) }
    var totalHeight by remember { mutableIntStateOf(0) }
    val offset = progress * totalHeight
    val nameEnd = gap + versionHeight
    Box(modifier = Modifier.padding(top = contentPadding.calculateTopPadding())) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged {
                    totalHeight = it.height
                    onHeightChanged(it.height)
                }
                .padding(top = 92.dp, bottom = HEADER_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .fadeStage(offset, nameEnd, nameEnd + nameHeight)
                        .size(88.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    // 原版 签名助手 的启动图标是「圆角方块 + 应用名」的满幅图，
                    // 用 140dp 放大后再被 96dp 的圆角框裁剪会把文字切掉。
                    // 这里让图标恰好填满框（ContentScale.Crop），既不出白边也不裁字。
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Text(
                text = stringResource(R.string.AppName),
                color = MiuixTheme.colorScheme.onBackground,
                fontSize = 35.sp,
                modifier = Modifier
                    .onSizeChanged { nameHeight = it.height }
                    .padding(top = 12.dp, bottom = 5.dp)
                    .fadeStage(offset, gap, nameEnd)
                    // 玻璃字：用 DstIn 让文字自身当遮罩，透出被糊过的背景
                    .then(
                        if (blur.active) {
                            Modifier.textureBlur(
                                backdrop = blur.backdrop,
                                shape = RoundedCornerShape(16.dp),
                                blurRadius = ABOUT_NAME_BLUR_RADIUS,
                                colors = BlurColors(blendColors = blur.logoColors),
                                contentBlendMode = BlendMode.DstIn,
                                enabled = true,
                            )
                        } else {
                            Modifier
                        },
                    ),
            )


            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 14.sp,
                modifier = Modifier
                    .onSizeChanged { versionHeight = it.height }
                    .fadeStage(offset, gap / 2, gap),
            )
        }
    }
}

/** 磨砂卡片所用的一组参数。 */
private class AboutBlur(
    val backdrop: LayerBackdrop,
    val logoColors: List<BlendColorEntry>,
    val active: Boolean,
)

/** 作者头像。资源来自原版作者本人，不重复造。 */
@Composable
private fun AuthorAvatar(drawableRes: Int) {
    Image(
        painter = painterResource(drawableRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .padding(end = 12.dp)
            .size(40.dp)
            .clip(CircleShape),
    )
}

// ---------------------------------------------------------------------------
// 常量与工具
// ---------------------------------------------------------------------------

/** 作者主页。全模块只有这一个作者。 */
private const val AUTHOR_URL = "https://github.com/xiangfa-test"

private val HEADER_GAP = 126.dp
private const val ABOUT_NAME_BLUR_RADIUS = 150f
private const val ICON_PX = 192

private fun Modifier.fadeStage(offset: Float, start: Float, end: Float) = graphicsLayer {
    val fraction = ((offset - start) / (end - start).coerceAtLeast(1f)).coerceIn(0f, 1f)
    alpha = 1f - fraction
    scaleX = 1f - 0.05f * fraction
    scaleY = scaleX
}

/** 一个致谢条目：名称 + 可选仓库地址（没有地址的只显示名字）。 */
private data class Acknowledgement(
    @param:StringRes val title: Int,
    val url: String? = null,
)

private val ACKNOWLEDGEMENTS = listOf(
    Acknowledgement(
        title = R.string.about_credit_signhook,
        url = "https://github.com/xihan123/SignHook",
    ),
    Acknowledgement(
        title = R.string.about_credit_xihan_author,
        url = "https://github.com/xihan123",
    ),
    Acknowledgement(
        title = R.string.about_lib_miuix,
        url = "https://github.com/compose-miuix-ui/miuix",
    ),
    Acknowledgement(
        title = R.string.about_lib_xposed,
        url = "https://github.com/libxposed/api",
    ),
    Acknowledgement(
        title = R.string.about_lib_lsposed,
        url = "https://github.com/LSPosed/LSPosed",
    ),
    Acknowledgement(
        title = R.string.about_lib_hyperlyrics,
        url = "https://github.com/juren233/HyperLyrics-Enhanced",
    ),
)

private fun buildTime(): String = runCatching {
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(BuildConfig.BUILD_TIME.toLong()))
}.getOrDefault(BuildConfig.BUILD_TIME)
