package com.xiang.signhelper.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.xiang.signhelper.config.Config
import com.xiang.signhelper.data.SignEntry
import com.xiang.signhelper.data.SignStore
import com.xiang.signhelper.ui.navigation3.LocalNavigator
import com.xiang.signhelper.ui.navigation3.Route
import com.xiang.signhelper.ui.navigation3.rememberNavigator
import com.xiang.signhelper.ui.screen.detail.EntryDetailScreen
import com.xiang.signhelper.ui.screen.detail.MultiSignerDetailScreen
import com.xiang.signhelper.ui.screen.installed.InstalledAppPickerScreen
import com.xiang.signhelper.ui.screen.main.MainScreen
import com.xiang.signhelper.ui.theme.AppTheme
import com.xiang.signhelper.util.SignatureUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

/**
 * 模块界面入口。
 *
 * 结构照 KernelSU / 参考项目：`NavDisplay` 一层导航栈，
 *
 * ```
 * Route.Main             容器页（应用目录 + 关于，底部悬浮液态玻璃栏）
 *   └ Route.InstalledPicker  二级页（选择已安装应用）
 * ```
 *
 * 转场动画、侧滑返回、系统返回键都由 miuix-nav 统一接管 —— 与之前的 参考项目
 * 是同一套参数（`NavDisplay` 默认弹簧 + `NavDisplayEffects` 的系统圆角裁剪 +
 * `NavSwipeDirection` 侧滑方向），没有自己手搓动画。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        // 条目仓库绑定 Context 并读一次磁盘；界面第一次组合就能拿到数据。
        runCatching { SignStore.init(applicationContext) }

        setContent {
            val darkMode = isSystemInDarkTheme()

            // 状态栏/导航栏透明并跟随深浅色。必须放在 setContent 里：
            // isSystemInDarkTheme() 是 @Composable，参与这个副作用的重启条件。
            DisposableEffect(darkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode },
                )
                window.isNavigationBarContrastEnforced = false
                onDispose { }
            }

            val navigator = rememberNavigator(Route.Main)

            // Miuix 的转场预设不带"可返回方向"，侧滑返回要按页注册（RTL 镜像）。
            val swipeDismiss = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
                NavSwipeDirection.RightToLeft
            } else {
                NavSwipeDirection.LeftToRight
            }

            CompositionLocalProvider(LocalNavigator provides navigator) {
                AppTheme {
                    Scaffold { _ ->
                        key(navigator.displayGeneration) {
                            NavDisplay(
                                backStack = navigator.backStack,
                                // 圆角裁剪半径跟随设备（折叠屏/平板取系统值）
                                effects = NavDisplayEffects(
                                    cornerClipRadius = rememberNavSystemCornerRadius(),
                                ),
                                onBack = { navigator.pop() },
                            ) {
                                // 容器页是栈底，不做侧滑返回
                                entry<Route.Main>(swipeDismiss = null) {
                                    MainScreen(
                                        onOpenInstalledPicker = { navigator.push(Route.InstalledPicker) },
                                    )
                                }
                                entry<Route.InstalledPicker>(swipeDismiss = swipeDismiss) {
                                    InstalledAppPickerScreen(
                                        onBack = { if (navigator.current() == Route.InstalledPicker) navigator.pop() },
                                        onPick = pick@{ packageName ->
                                            val meta = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    SignatureUtil.readInstalledApp(this@MainActivity, packageName)
                                                }.getOrNull()
                                            }
                                            if (navigator.current() != Route.InstalledPicker) return@pick
                                            if (meta == null) {
                                                android.widget.Toast.makeText(
                                                    this@MainActivity,
                                                    com.xiang.signhelper.R.string.catalog_pick_installed_failed,
                                                    android.widget.Toast.LENGTH_SHORT,
                                                ).show()
                                                return@pick
                                            }
                                            val existing = SignStore.entries.firstOrNull {
                                                it.packageName == meta.packageName
                                            }
                                            SignStore.add(
                                                existing?.copy(
                                                    apkName = meta.apkName,
                                                    originalSignature = meta.signatureHex,
                                                ) ?: SignEntry(
                                                    packageName = meta.packageName,
                                                    apkName = meta.apkName,
                                                    originalSignature = meta.signatureHex,
                                                    forgedSignature = "",
                                                    isForged = false,
                                                ),
                                            )
                                            // 多签名应用走专属页；入库后再判断，条目一定存在。
                                            val multi = SignStore.entries
                                                .firstOrNull { it.packageName == packageName }
                                                ?.isMultiSigner == true
                                            val detail = if (multi) {
                                                Route.MultiSignerDetail(packageName, fromPicker = true)
                                            } else {
                                                Route.EntryDetail(packageName, fromPicker = true)
                                            }
                                            navigator.openFromPicker(detail, returnHome = Config.pickTarget() == "home")
                                        },
                                    )
                                }
                                entry<Route.EntryDetail>(swipeDismiss = swipeDismiss) { entry ->
                                    FinishPickerEntrance(entry)
                                    EntryDetailScreen(
                                        packageName = entry.packageName,
                                        onBack = { if (navigator.current() == entry) navigator.pop() },
                                    )
                                }
                                entry<Route.MultiSignerDetail>(swipeDismiss = swipeDismiss) { entry ->
                                    FinishPickerEntrance(entry)
                                    MultiSignerDetailScreen(
                                        packageName = entry.packageName,
                                        onBack = { if (navigator.current() == entry) navigator.pop() },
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

/** 等待实际转场结束，包含关闭系统动画时的零时长入场。 */
@Composable
private fun FinishPickerEntrance(entry: Route) {
    val transition = LocalNavTransitionScope.current
    val navigator = LocalNavigator.current
    LaunchedEffect(entry, transition) {
        snapshotFlow { !transition.isRunning && transition.relativeDepth == 0f }.first { it }
        navigator.finishEntrance(entry)
    }
}
