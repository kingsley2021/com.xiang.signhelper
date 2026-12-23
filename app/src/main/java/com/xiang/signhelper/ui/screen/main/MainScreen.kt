package com.xiang.signhelper.ui.screen.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.xiang.signhelper.config.Config
import com.xiang.signhelper.data.SignStore
import com.xiang.signhelper.ui.component.LocalBottomBlurBackdrop
import com.xiang.signhelper.ui.component.LocalEnableBlur
import com.xiang.signhelper.ui.component.bottombar.BottomBarDestination
import com.xiang.signhelper.ui.component.bottombar.FloatingBottomBar
import com.xiang.signhelper.ui.component.bottombar.bottomBarContentPadding
import com.xiang.signhelper.ui.component.rememberBlurBackdrop
import com.xiang.signhelper.ui.navigation3.LocalNavigator
import com.xiang.signhelper.ui.navigation3.Route
import com.xiang.signhelper.ui.screen.about.AboutScreen
import com.xiang.signhelper.ui.screen.catalog.CatalogScreen
import com.xiang.signhelper.ui.screen.oobe.OobeScreen
import com.xiang.signhelper.ui.screen.settings.SettingsScreen
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop

/**
 * 容器页：底部导航 + 三个页签（应用目录 / 设置 / 关于）。
 *
 * 条目详情通过 miuix-nav 的 [Route.EntryDetail] 进入，转场和侧滑返回交给框架，
 * 不再自己写 AnimatedContent。
 */
@Composable
fun MainScreen(
    onOpenInstalledPicker: () -> Unit = {},
) {
    var oobeDone by rememberSaveable { mutableStateOf(Config.isOobeDone()) }
    if (!oobeDone) {
        OobeScreen(onDone = { oobeDone = true })
        return
    }

    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val tabs = BottomBarDestination.entries
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val bottomPadding = bottomBarContentPadding() + 12.dp

    val enableBlur = LocalEnableBlur.current
    val bottomBackdrop = rememberBlurBackdrop(enableBlur)

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }
    val contentAlpha by animateFloatAsState(
        targetValue = if (contentVisible) 1f else 0f,
        animationSpec = tween(300),
        label = "main_fade_in",
    )

    Box(modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { alpha = contentAlpha }) {
    CompositionLocalProvider(
        LocalBottomBlurBackdrop provides bottomBackdrop,
    ) {
        Scaffold(
            bottomBar = {
                FloatingBottomBar(
                    selectedIndex = pagerState.targetPage,
                    onSelect = { index ->
                        if (index != pagerState.targetPage || pagerState.isScrollInProgress) {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                    },
                )
            },
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (bottomBackdrop != null) {
                            Modifier.layerBackdrop(bottomBackdrop)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { tabs[it] },
                    overscrollEffect = null,
                ) { page ->
                    when (tabs[page]) {
                        BottomBarDestination.Catalog -> CatalogScreen(
                            bottomPadding = bottomPadding,
                            isForeground = navigator.current() == Route.Main && pagerState.settledPage == page,
                            onOpenInstalledPicker = onOpenInstalledPicker,
                            onOpenDetail = { packageName, fromPicker ->
                                // 多签名应用走专属页面，其余仍是原来的详情页。
                                val multi = SignStore.entries
                                    .firstOrNull { it.packageName == packageName }
                                    ?.isMultiSigner == true
                                navigator.push(
                                    if (multi) {
                                        Route.MultiSignerDetail(packageName, fromPicker)
                                    } else {
                                        Route.EntryDetail(packageName, fromPicker)
                                    },
                                )
                            },
                        )

                        BottomBarDestination.Settings -> SettingsScreen(
                            bottomPadding = bottomPadding,
                            onReplayOobe = { oobeDone = false },
                        )

                        BottomBarDestination.About -> AboutScreen(bottomPadding = bottomPadding)
                    }
                }
            }
        }
    }
    }
}
