package com.xiang.signhelper.ui.screen.oobe

import androidx.compose.ui.draw.rotate
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xiang.signhelper.R
import com.xiang.signhelper.config.Config
import com.xiang.signhelper.ui.screen.settings.applyUiLanguage
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.*
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class Step(val title: Int, val symbol: VariableSymbol) {
    Welcome(R.string.page_home, MiuixIcons.Symbol.HomeScreen),
    Language(R.string.setup_language, MiuixIcons.Symbol.Translate),
    Intro(R.string.setup_intro, MiuixIcons.Symbol.GridView),
    Terms(R.string.oobe_disclaimer_title, MiuixIcons.Symbol.Security1),
    Environment(R.string.oobe_environment, MiuixIcons.Symbol.MyDevice),
    ReturnTo(R.string.oobe_pick_title, MiuixIcons.Symbol.AppSettings),
    Finish(R.string.oobe_success_title, MiuixIcons.Symbol.Rocket),
}

@Composable
fun OobeScreen(onDone: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.Welcome) }
    var pickTarget by rememberSaveable { mutableStateOf(Config.pickTarget()) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var language by rememberSaveable { mutableStateOf(Config.appLanguage()) }
    val context = LocalContext.current
    val transition = androidx.compose.animation.core.updateTransition(step, label = "setup")
    val ready = transition.currentState == step
    val canContinue = step != Step.Terms || agreed
    fun back() {
        if (ready && step != Step.Welcome) step = Step.entries[step.ordinal - 1]
    }
    fun next() {
        if (!ready || !canContinue) return
        if (step == Step.Finish) {
            Config.setPickTarget(pickTarget)
            Config.setOobeDone(true)
            onDone()
        } else {
            step = Step.entries[step.ordinal + 1]
        }
    }
    BackHandler(enabled = step != Step.Welcome) { back() }

    val colors = MiuixTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val tint by animateFloatAsState(if (step == Step.Welcome) 1f else 0f, tween(360))
    val gradient = if (dark) listOf(Color(0xFF142949), Color(0xFF172139), Color(0xFF0D111D))
        else listOf(Color(0xFFAACBFF), Color(0xFFD1E4FF), Color(0xFFF0F7FF))
    BoxWithConstraints(
        Modifier.fillMaxSize().background(colors.surface)
            .background(Brush.linearGradient(gradient), alpha = tint)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 500.dp
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (step != Step.Welcome) SetupHeader(step, ::back)
            transition.AnimatedContent(
                modifier = Modifier.fillMaxWidth().weight(1f),
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(330)) { direction * it / 4 } + fadeIn(tween(300)))
                        .togetherWith(slideOutHorizontally(tween(230)) { -direction * it / 4 } + fadeOut(tween(200)))
                },
            ) { page ->
                if (page == Step.Welcome) {
                    Welcome(compact, ::next)
                } else {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (page == Step.Finish) Arrangement.Center else Arrangement.Top,
                    ) {
                        Symbol(page.symbol, Modifier.size(if (compact) 38.dp else 58.dp), colors.primary)
                        Spacer(Modifier.height(if (compact) 8.dp else 18.dp))
                        Text(stringResource(page.title), fontSize = 25.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                        Spacer(Modifier.height(if (compact) 14.dp else 32.dp))
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            when (page) {
                                Step.Language -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    for ((tag, label) in listOf("system" to R.string.settings_language_system,
                                        "zh-CN" to R.string.settings_language_zh, "en" to R.string.settings_language_en)) {
                                        Choice(stringResource(label), language == tag) {
                                            if (language != tag) {
                                                language = tag
                                                applyUiLanguage(context, tag)
                                            }
                                        }
                                    }
                                }
                                Step.Intro -> Card(Modifier.fillMaxWidth()) {
                                    InfoRow(R.string.catalog_pick_installed, stringResource(R.string.catalog_pick_installed_summary), MiuixIcons.Symbol.GridView)
                                    InfoRow(R.string.setup_search, stringResource(R.string.catalog_search_hint), MiuixIcons.Symbol.Search)
                                    InfoRow(R.string.catalog_backup, stringResource(R.string.catalog_backup_summary), MiuixIcons.Symbol.Backup)
                                    InfoRow(R.string.catalog_restore, stringResource(R.string.catalog_restore_summary), MiuixIcons.Symbol.Refresh)
                                }
                                Step.Terms -> {
                                    Card(Modifier.fillMaxWidth()) {
                                        Text(stringResource(R.string.oobe_disclaimer_body).replace("\n", "\n\n"),
                                            modifier = Modifier.padding(18.dp), style = MiuixTheme.textStyles.body1)
                                    }
                                    Choice(stringResource(R.string.setup_consent), agreed, checkbox = true) { agreed = !agreed }
                                }
                                Step.Environment -> Environment()
                                Step.ReturnTo -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Choice(stringResource(R.string.oobe_pick_detail), pickTarget == "home",
                                        stringResource(R.string.oobe_home_note)) { pickTarget = "home" }
                                    Choice(stringResource(R.string.oobe_pick_list), pickTarget == "list",
                                        stringResource(R.string.oobe_list_note)) { pickTarget = "list" }
                                }
                                Step.Finish -> Text(
                                    stringResource(if (pickTarget == "home") R.string.oobe_home_note else R.string.oobe_list_note),
                                    Modifier.fillMaxWidth(), color = colors.onSurfaceVariantSummary, textAlign = TextAlign.Center)
                                Step.Welcome -> Unit
                            }
                        }
                    }
                }
            }
            if (step != Step.Welcome) {
                Row(
                    Modifier.padding(vertical = if (compact) 8.dp else 22.dp)
                        .shadow(10.dp, CircleShape)
                        .background(colors.surfaceContainer, CircleShape)
                        .border(1.dp, Color.White.copy(alpha = if (dark) 0.16f else 0.8f), CircleShape)
                        .clickable(enabled = canContinue && ready, role = Role.Button, onClick = ::next)
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val color = if (canContinue) colors.primary else colors.onSurface.copy(alpha = 0.38f)
                    Text(stringResource(if (step == Step.Finish) R.string.oobe_confirm else R.string.setup_continue),
                        color = color, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Symbol(MiuixIcons.Symbol.ChevronForward, Modifier.size(16.dp), color)
                }
            }
        }
    }
}

@Composable
private fun Symbol(icon: VariableSymbol, modifier: Modifier, color: Color, description: String? = null) {
    Icon(painter = rememberSymbolPainter(icon), contentDescription = description, modifier = modifier, tint = color)
}

@Composable
private fun Welcome(compact: Boolean, next: () -> Unit) {
    val title = if (isSystemInDarkTheme()) Color(0xFFD6E6FF) else Color(0xFF143770)
    Column(Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Spacer(Modifier.weight(1.4f))
        Image(painterResource(R.drawable.ic_launcher), null,
            Modifier.size(if (compact) 80.dp else 100.dp).shadow(14.dp, RoundedCornerShape(25.dp))
                .clip(RoundedCornerShape(25.dp)))
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.page_home), fontSize = 38.sp, fontWeight = FontWeight.Bold, color = title)
        Spacer(Modifier.weight(1f).heightIn(min = 20.dp))
        GlassFloatingActionButton(onClick = next, size = 68.dp, fill = Color.White.copy(alpha = 0.30f)) {
            Symbol(MiuixIcons.Symbol.Back, Modifier.size(30.dp).rotate(180f), title, stringResource(R.string.setup_continue))
        }
        Spacer(Modifier.weight(0.55f))
    }
}

@Composable
private fun SetupHeader(step: Step, back: () -> Unit) {
    val count = Step.entries.lastIndex
    val colors = MiuixTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        GlassIconButton(onClick = back, modifier = Modifier.align(Alignment.CenterStart), size = 44.dp) {
            Symbol(MiuixIcons.Symbol.Back, Modifier.size(22.dp), colors.onSurface, stringResource(R.string.common_back))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_launcher), null, Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.page_home), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Text("${step.ordinal} / $count", fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterEnd).shadow(5.dp, CircleShape)
                .background(colors.surfaceContainer, CircleShape).padding(horizontal = 12.dp, vertical = 5.dp),
            style = MiuixTheme.textStyles.footnote1)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (index in 1..count) {
            val color by animateColorAsState(when {
                index == step.ordinal -> colors.primary
                index < step.ordinal -> colors.primary.copy(alpha = 0.52f)
                else -> colors.onSurface.copy(alpha = 0.15f)
            })
            val width by animateFloatAsState(if (index == step.ordinal) 2f else 1f)
            Box(Modifier.weight(width).height(4.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun Choice(label: String, checked: Boolean, note: String? = null, checkbox: Boolean = false, click: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val background by animateColorAsState(if (checked) colors.primary.copy(alpha = 0.13f)
        .compositeOver(colors.surfaceContainer) else colors.surfaceContainer)
    Card(
        modifier = Modifier.fillMaxWidth().semantics {
            role = if (checkbox) Role.Checkbox else Role.RadioButton
            if (checkbox) toggleableState = androidx.compose.ui.state.ToggleableState(checked) else selected = checked
        },
        colors = CardDefaults.defaultColors(color = background),
        onClick = click,
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = if (checked) colors.primary else colors.onSurface, fontWeight = FontWeight.Medium)
                if (note != null) Text(note, modifier = Modifier.padding(top = 6.dp), style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary)
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(24.dp).background(if (checked) colors.primary else colors.onSurface.copy(alpha = 0.12f),
                CircleShape), contentAlignment = Alignment.Center) {
                if (checked) Text("✓", color = colors.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Environment() {
    val connected by Config.frameworkConnected.collectAsStateWithLifecycle()
    Card(Modifier.fillMaxWidth()) {
        InfoRow(R.string.setup_system, "Android ${Build.VERSION.RELEASE}  ·  API ${Build.VERSION.SDK_INT}", MiuixIcons.Symbol.MyDevice)
        InfoRow(R.string.setup_device, Build.MODEL, MiuixIcons.Symbol.Device)
        InfoRow(R.string.setup_framework, stringResource(if (connected) R.string.oobe_connected else R.string.oobe_disconnected),
            MiuixIcons.Symbol.Link, connected)
    }
}

@Composable
private fun InfoRow(label: Int, summary: String, icon: VariableSymbol, connected: Boolean? = null) {
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Symbol(icon, Modifier.size(23.dp), colors.onSurface)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), fontWeight = FontWeight.SemiBold)
            Text(summary, Modifier.padding(top = 4.dp), style = MiuixTheme.textStyles.body2, color = colors.onSurfaceVariantSummary)
        }
        if (connected != null) {
            Box(Modifier.size(10.dp).background(if (connected) Color(0xFF21AE65) else colors.onSurfaceVariantSummary, CircleShape))
        }
    }
}
