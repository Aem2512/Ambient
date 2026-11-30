package ambient.aem

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import io.github.tianli0.coui17.patterns.LocalIsDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import io.github.suqi8.coui.kmp.basic.CardListPosition
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Ok
import io.github.suqi8.coui.kmp.icon.extended.ContactsCircle
import io.github.suqi8.coui.kmp.icon.extended.Background
import io.github.suqi8.coui.kmp.icon.extended.Messages
import io.github.suqi8.coui.kmp.icon.extended.Timer
import io.github.suqi8.coui.kmp.icon.extended.GridView
import io.github.suqi8.coui.kmp.icon.extended.Rename
import io.github.suqi8.coui.kmp.icon.extended.Forward
import io.github.suqi8.coui.kmp.icon.extended.Lock
import io.github.suqi8.coui.kmp.icon.extended.WorldClock
import io.github.suqi8.coui.kmp.icon.extended.Layers
import io.github.suqi8.coui.kmp.icon.extended.Favorites
import io.github.suqi8.coui.kmp.icon.extended.Send
import io.github.suqi8.coui.kmp.icon.extended.ReplyAll
import io.github.suqi8.coui.kmp.icon.extended.HorizontalSplit
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.icon.extended.Settings
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.blur.LocalBlurEnabled
import io.github.suqi8.coui.kmp.preference.ArrowPreference as CouiArrowPreference
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.icon.extended.Hide
import io.github.suqi8.coui.kmp.icon.extended.Theme
import io.github.suqi8.coui.kmp.icon.extended.Report
import io.github.suqi8.coui.kmp.icon.extended.Tune
import io.github.suqi8.coui.kmp.icon.extended.Unlock
import io.github.suqi8.coui.kmp.icon.extended.Phone
import io.github.suqi8.coui.kmp.icon.extended.Help
import io.github.suqi8.coui.kmp.icon.extended.UploadCloud
import io.github.suqi8.coui.kmp.icon.extended.Import
import io.github.suqi8.coui.kmp.icon.extended.Reset
import io.github.suqi8.coui.kmp.icon.extended.Notes
import io.github.suqi8.coui.kmp.icon.extended.Copy
import io.github.suqi8.coui.kmp.icon.extended.Delete
import io.github.suqi8.coui.kmp.icon.extended.Refresh
import io.github.suqi8.coui.kmp.icon.extended.Download
import io.github.suqi8.coui.kmp.icon.extended.Alarm
import io.github.suqi8.coui.kmp.preference.RadioButtonPreference
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.tianli0.coui17.patterns.COUI17Theme
import io.github.tianli0.coui17.patterns.GroupCard
import io.github.tianli0.coui17.patterns.LazyGroupRow
import io.github.tianli0.coui17.patterns.Page
import io.github.tianli0.coui17.patterns.PageDefaults
import io.github.tianli0.coui17.patterns.SectionHeader
import io.github.tianli0.coui17.patterns.TextInput
import io.github.tianli0.coui17.patterns.pageContainerColor
import io.github.tianli0.coui17.patterns.pageFlingBehavior
import io.github.tianli0.coui17.patterns.pageListPadding
import io.github.tianli0.coui17.patterns.pageScroll
import io.github.tianli0.coui17.patterns.rememberPageListState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Settings, built from ColorOS 17 components (COUI17). */
class MainActivity : ComponentActivity() {
    private val resumed = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Updater.schedule(this, false)
        val start = intent?.getStringExtra("page")
        setContent { SettingsApp(resumed.intValue, start) }
    }

    override fun onResume() {
        super.onResume()
        resumed.intValue++
    }
}

private enum class Screen { Guide, Main, Content, Packs, Shape, Updates, Advanced, Tuning, Log }


private fun test(ctx: Context, contact: Boolean) = Tester.send(ctx, contact)

private val TESTS = listOf(
    Triple(Tester.NOTE, "Send Test Notification", COUIIcons.Send),
    Triple(Tester.MESSAGE, "Send Test Message", COUIIcons.Messages),
    Triple(Tester.STACK, "Send Stacked Notifications", COUIIcons.Layers),
    Triple(Tester.STACK_MSG, "Send Stacked Messages", COUIIcons.ReplyAll),
    Triple(Tester.TWO_APPS, "Send From Two Apps", COUIIcons.HorizontalSplit),
)

/** The five tests as rows of a group card, starting at row [from] of [total]. */
@Composable
private fun TestRows(from: Int, total: Int) {
    val ctx = LocalContext.current
    TESTS.forEachIndexed { i, (kind, title, icon) ->
        ArrowPreference(
            title = title,
            startAction = tile(icon, 0xFF0A84FF),
            cardListPosition = cardListPositionOf(from + i, total),
            onClick = { Tester.send(ctx, kind) },
        )
    }
}

/** A confirmation window (resets). */
@Composable
private fun Confirm(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.foundation.layout.Column(
            Modifier
                .fillMaxWidth()
                .background(pageContainerColor(), androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                .padding(top = 22.dp, bottom = 6.dp),
        ) {
            Text(text = title, fontSize = 19.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 24.dp))
            Text(text = text, fontSize = 14.sp, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp))
            GroupCard(bottom = 10.dp) {
                ArrowPreference(title = action, cardListPosition = cardListPositionOf(0, 2), onClick = { onConfirm(); onDismiss() })
                ArrowPreference(title = "Cancel", cardListPosition = cardListPositionOf(1, 2), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun SettingsApp(tick: Int, start: String? = null) {
    val ctx = LocalContext.current
    var screen by rememberSaveable {
        mutableStateOf(if (start == "updates") Screen.Updates else if (P.on(ctx, P.GUIDE_DONE)) Screen.Main else Screen.Guide)
    }
    val back = {
        if (screen == Screen.Guide) P.set(ctx, P.GUIDE_DONE, true)
        screen = if (screen == Screen.Log || screen == Screen.Tuning) Screen.Advanced else Screen.Main
    }
    // the phone's own accent colour (Material You / ColorOS theme colour) for switches, sliders, links
    val accent = remember(tick) {
        try {
            io.github.tianli0.coui17.patterns.Accent(
                Color(ctx.getColor(android.R.color.system_accent1_600)),
                Color(ctx.getColor(android.R.color.system_accent1_300)),
            )
        } catch (_: Throwable) { io.github.tianli0.coui17.patterns.Accent.Blue }
    }
    COUI17Theme(accent = accent, platformMaterials = true) {
        BackHandler(enabled = screen != Screen.Main) { back() }
        Box(Modifier.fillMaxSize().background(pageContainerColor())) {
            CompositionLocalProvider(LocalBlurEnabled provides true) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        val push = targetState.ordinal > initialState.ordinal
                        val o = spring<IntOffset>(dampingRatio = 1f, stiffness = 380f)
                        (slideInHorizontally(o) { if (push) it / 4 else -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally(o) { if (push) -it / 4 else it / 4 } + fadeOut())
                    },
                    label = "page",
                ) { s ->
                    when (s) {
                        Screen.Main -> MainPage(tick) { screen = it }
                        Screen.Guide -> GuidePage(tick) { back() }
                        Screen.Content -> ContentPage(back)
                        Screen.Packs -> PacksPage(back)
                        Screen.Shape -> ShapePage(back)
                        Screen.Advanced -> AdvancedPage(back, { screen = it }) { P.resetAll(ctx); screen = Screen.Guide }
                        Screen.Log -> LogPage(back)
                        Screen.Tuning -> TuningPage(back)
                        Screen.Updates -> UpdatesPage(back, tick)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        state = rememberPageListState(),
        modifier = Modifier.fillMaxWidth().pageScroll(),
        contentPadding = pageListPadding(),
        flingBehavior = pageFlingBehavior(),
        content = content,
    )
}

/** A switch bound to a saved setting. */
@Composable
private fun PrefSwitch(title: String, key: String, pos: CardListPosition, summary: String? = null,
                       icon: (@Composable () -> Unit)? = null, onChange: (Boolean) -> Unit = {}) {
    val ctx = LocalContext.current
    var v by remember(key) { mutableStateOf(P.on(ctx, key)) }
    SwitchPreference(
        checked = v,
        onCheckedChange = { v = it; P.set(ctx, key, it); onChange(it) },
        title = title,
        summary = summary,
        startAction = icon,
        cardListPosition = pos,
    )
}

// ---------------------------------------------------------------- main

private class Perms(val listener: Boolean, val a11y: Boolean, val overlay: Boolean, val battery: Boolean, val bt: Boolean) {
    val all: Boolean get() = listener && a11y && overlay && battery && bt
}

private fun readPerms(ctx: Context): Perms {
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
    val me = ComponentName(ctx, SleepService::class.java)
    val a11y = enabled.split(':').any { it.equals(me.flattenToString(), true) || it.equals(me.flattenToShortString(), true) }
    return Perms(
        listener = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName),
        a11y = a11y,
        overlay = Settings.canDrawOverlays(ctx),
        battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName),
        bt = ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED,
    )
}

private fun open(ctx: Context, i: Intent) {
    try {
        ctx.startActivity(i)
    } catch (e: Exception) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
        } catch (_: Exception) {}
    }
}

@Composable
private fun MainPage(tick: Int, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val perms = remember(tick) { readPerms(ctx) }
    val pkgUri = Uri.parse("package:" + ctx.packageName)
    val packName = remember(tick) {
        val p = P.iconPack(ctx)
        if (p.isEmpty()) "None" else Icons.listPacks(ctx)[p] ?: "None"
    }
    val contentStatus = remember(tick) {
        when {
            !P.on(ctx, P.CONTENT) -> "Off"
            P.on(ctx, P.CONTENT_ALL) -> "All Apps"
            else -> "${P.contentOff(ctx).size} Hidden"
        }
    }
    var timeout by remember { mutableIntStateOf(P.timeout(ctx)) }
    val shapeKey = remember(tick) { P.iconShape(ctx) }
    var iconSize by remember { mutableIntStateOf(P.iconSize(ctx)) }
    var textSize by remember { mutableIntStateOf(P.textSize(ctx)) }

    val missing = remember(tick) { missingNames(perms) }
    var warnGone by remember(tick) { mutableStateOf(P.sp(ctx).getString("warnDismissed", "") == missing) }
    Page(title = "Ambient", immersive = true) {
        StretchList {
            if (missing.isNotEmpty() && !warnGone) {
                item {
                    PermissionWarning(
                        missing = missing,
                        onFix = { go(Screen.Guide) },
                        onDismiss = { P.sp(ctx).edit().putString("warnDismissed", missing).apply(); warnGone = true },
                    )
                }
            }
            if (!perms.all) {
                item { SectionHeader("Setup") }
                item {
                    GroupCard {
                        val rows: List<Triple<String, Boolean, () -> Unit>> = listOf(
                            Triple("Notification Access", perms.listener) { open(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                            Triple("Accessibility (wake & sleep)", perms.a11y) { open(ctx, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            Triple("Display Over Other Apps", perms.overlay) { open(ctx, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri)) },
                            Triple("Battery: Unrestricted", perms.battery) { open(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri)) },
                            Triple("Nearby Devices (watch check)", perms.bt) {
                                (ctx as? ComponentActivity)?.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
                            },
                        )
                        val n = rows.size + 1
                        rows.forEachIndexed { i, (title, ok, fix) ->
                            ArrowPreference(
                                title = title,
                                statusText = if (ok) "On" else "Set up",
                                cardListPosition = cardListPositionOf(i, n),
                                onClick = if (ok) null else fix,
                            )
                        }
                        ArrowPreference(
                            title = "App Info",
                            summary = "Switch greyed out? Tap ⋮ and Allow restricted settings. Also turn off the system's own wake screen for notifications.",
                            cardListPosition = cardListPositionOf(n - 1, n),
                            onClick = { open(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)) },
                        )
                    }
                }
            }
            item {
                GroupCard {
                    val n = 12
                    PrefSwitch("Enabled", P.ENABLED, cardListPositionOf(0, n), icon = tile(COUIIcons.Ok, 0xFF34C759))
                    PrefSwitch("Contact Photos", P.PHOTOS, cardListPositionOf(1, n), icon = tile(COUIIcons.ContactsCircle, 0xFF0A84FF))
                    PrefSwitch("Blurred Background", P.BLUR, cardListPositionOf(2, n), icon = tile(COUIIcons.Background, 0xFF8E5CF7))
                    ArrowPreference(
                        title = "Show Content",
                        statusText = contentStatus,
                        startAction = tile(COUIIcons.Messages, 0xFF30D158),
                        cardListPosition = cardListPositionOf(3, n),
                        onClick = { go(Screen.Content) },
                    )
                    SliderPreference(
                        value = timeout / 1000f,
                        onValueChange = {
                            val nv = (it * 1000f / P.TIMEOUT_STEP).roundToInt() * P.TIMEOUT_STEP
                            if (nv != timeout) tick(ctx)
                            timeout = nv
                            P.timeout(ctx, timeout)
                        },
                        title = "Timeout",                        startAction = tile(COUIIcons.Timer, 0xFFFF9500),
                        valueText = if (timeout % 1000 == 0) "${timeout / 1000} s" else "${timeout / 1000}.5 s",
                        valueRange = P.TIMEOUT_MIN / 1000f..P.TIMEOUT_MAX / 1000f,
                        steps = (P.TIMEOUT_MAX - P.TIMEOUT_MIN) / P.TIMEOUT_STEP - 1,
                        cardListPosition = cardListPositionOf(4, n),
                    )
                    SliderPreference(
                        value = iconSize.toFloat(),
                        onValueChange = { val nv = (it / 5f).roundToInt() * 5; if (nv != iconSize) tick(ctx); iconSize = nv; P.iconSize(ctx, iconSize) },
                        title = "Icon Size",                        startAction = tile(COUIIcons.GridView, 0xFF5856D6),
                        valueText = "$iconSize%",
                        valueRange = P.ICON_MIN.toFloat()..P.ICON_MAX.toFloat(),
                        steps = (P.ICON_MAX - P.ICON_MIN) / 5 - 1,
                        cardListPosition = cardListPositionOf(5, n),
                    )
                    SliderPreference(
                        value = textSize.toFloat(),
                        onValueChange = { val nv = (it / 5f).roundToInt() * 5; if (nv != textSize) tick(ctx); textSize = nv; P.textSize(ctx, textSize) },
                        title = "Text Size",                        startAction = tile(COUIIcons.Rename, 0xFF64748B),
                        valueText = "$textSize%",
                        valueRange = P.TEXT_MIN.toFloat()..P.TEXT_MAX.toFloat(),
                        steps = (P.TEXT_MAX - P.TEXT_MIN) / 5 - 1,
                        cardListPosition = cardListPositionOf(6, n),
                    )
                    PrefSwitch("Dismiss on Raise", P.RAISE, cardListPositionOf(7, n), icon = tile(COUIIcons.Forward, 0xFFFF9F0A))
                    PrefSwitch("Return to Sleep", P.SLEEP, cardListPositionOf(8, n), icon = tile(COUIIcons.Lock, 0xFF5E5CE6))
                    PrefSwitch("Show with Smartwatch Connected", P.WATCH, cardListPositionOf(9, n), icon = tile(COUIIcons.WorldClock, 0xFF30B0C7))
                    ArrowPreference(
                        title = "Icon Pack",                        startAction = tile(COUIIcons.Layers, 0xFFFF375F),
                        statusText = packName,
                        cardListPosition = cardListPositionOf(10, n),
                        onClick = { go(Screen.Packs) },
                    )
                    ArrowPreference(
                        title = "Icon Shape",                        startAction = tile(COUIIcons.Favorites, 0xFFFF6B3D),
                        statusText = SHAPES.firstOrNull { it.first == shapeKey }?.second ?: "Squircle",
                        cardListPosition = cardListPositionOf(11, n),
                        onClick = { go(Screen.Shape) },
                    )
                }
            }
            item {
                GroupCard {
                    TestRows(0, TESTS.size)
                }
            }
            item {
                GroupCard {
                    val updateReady = remember(tick) { Updater.available(ctx) }
                    ArrowPreference(
                        title = "Updates",                        startAction = tile(COUIIcons.Update, 0xFF34C759),
                        statusText = if (updateReady) "Update available" else null,
                        cardListPosition = cardListPositionOf(0, 2),
                        onClick = { go(Screen.Updates) },
                    )
                    ArrowPreference(
                        title = "Advanced",                        startAction = tile(COUIIcons.Settings, 0xFF8E8E93),
                        cardListPosition = cardListPositionOf(1, 2),
                        onClick = { go(Screen.Advanced) },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- row icons + haptics

/** The leading glyph of a settings row: a white icon on a coloured ColorOS squircle. */
@Composable
private fun IconTile(icon: ImageVector, color: Color) {
    Box(Modifier.size(30.dp).background(color, SquircleShape(8.dp)), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

private fun tile(icon: ImageVector, color: Long): @Composable () -> Unit = { IconTile(icon, Color(color)) }

/**
 * A settings row. Rows that do something get COUI's arrow; rows that only show a value
 * (Installed, Latest...) or can't be used right now get no arrow.
 */
@Composable
private fun ArrowPreference(
    title: String,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    cardListPosition: CardListPosition = CardListPosition.None,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    statusText: String? = null,
) {
    if (onClick != null && enabled) {
        CouiArrowPreference(title = title, summary = summary, startAction = startAction,
            cardListPosition = cardListPosition, onClick = onClick, statusText = statusText)
        return
    }
    BasicComponent(
        title = title, summary = summary, startAction = startAction,
        cardListPosition = cardListPosition, enabled = enabled,
        endActions = if (statusText == null) null else ({
            Text(
                text = statusText,
                modifier = Modifier.padding(start = 24.dp, end = 4.dp).widthIn(max = 162.dp).align(androidx.compose.ui.Alignment.CenterVertically),
                style = COUITheme.textStyles.body2,
                color = COUITheme.colorScheme.onSurfaceSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }),
    )
}

/** A light tick for each slider step (Advanced > Slider Haptics). */
private fun tick(ctx: Context) {
    if (!P.on(ctx, P.SLIDER_HAPTIC)) return
    val v = (ctx as? android.app.Activity)?.window?.decorView ?: return
    v.performHapticFeedback(
        if (android.os.Build.VERSION.SDK_INT >= 34) android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        else android.view.HapticFeedbackConstants.CLOCK_TICK,
    )
}

// ---------------------------------------------------------------- hero

/**
 * The main page's list, led by a wide Ambient logo card. Pulling down past the top stretches the
 * card (with resistance) and the logo grows; letting go springs it back, like ColorOS. The rest of
 * the list keeps COUI's own overscroll at the bottom.
 */
@Composable
private fun StretchList(content: LazyListScope.() -> Unit) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pull = remember { androidx.compose.animation.core.Animatable(0f) }
    val conn = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                if (available.y < 0f && pull.value > 0f) {
                    val c = maxOf(available.y, -pull.value)
                    scope.launch { pull.snapTo(pull.value + c) }
                    return Offset(0f, c)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                if (available.y > 0f && source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) {
                    val resist = 0.55f / (1f + pull.value / 380f)   // the further you pull, the harder it gets
                    scope.launch { pull.snapTo(pull.value + available.y * resist) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (pull.value > 0f) {
                    pull.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 260f))
                    return available
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    LazyColumn(
        state = rememberPageListState(),
        modifier = Modifier.fillMaxWidth().pageScroll().nestedScroll(conn),
        contentPadding = pageListPadding(),
        flingBehavior = pageFlingBehavior(),
    ) {
        item { Hero(pull.value) }
        content()
    }
}

/** A landscape version of the app icon: the rings on a wide black card with a soft accent glow. */
@Composable
private fun Hero(pull: Float) {
    val ctx = LocalContext.current
    val glow = remember { try { Color(ctx.getColor(android.R.color.system_accent1_400)) } catch (_: Throwable) { Color(0xFF3D8BFF) } }
    val extra = with(LocalDensity.current) { pull.toDp() }
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    val breath by androidx.compose.animation.core.rememberInfiniteTransition(label = "hero").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(5600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "breath",
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageDefaults.CardGutter)
            .padding(bottom = PageDefaults.GroupSpacing)
            .height(190.dp + extra)
            .clip(shape),
    ) {
        val w = size.width
        drawRect(Color(0xFF050507))
        drawRect(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(glow.copy(alpha = 0.38f + 0.06f * breath), glow.copy(alpha = 0.10f), Color.Transparent),
                center = center, radius = w * 0.58f,
            ),
        )
        val z = 1f + pull / 650f                    // the logo grows as you pull
        val r = 190.dp.toPx() * 0.27f * z
        // a slow, barely-there breath: the outer rings swell a little and glow a touch brighter
        drawCircle(Color.White.copy(alpha = 0.16f + 0.05f * breath), r * (1f + 0.03f * breath), center)
        drawCircle(Color.White.copy(alpha = 0.33f + 0.04f * breath), r * 0.71f * (1f + 0.015f * breath), center)
        drawCircle(Color.White, r * 0.375f, center)
    }
}

// ---------------------------------------------------------------- missing-permission warning

/** The permissions Ambient cannot work without, by name (empty when all is well). */
private fun missingNames(p: Perms): String = listOfNotNull(
    if (!p.listener) "Notification Access" else null,
    if (!p.a11y) "Accessibility" else null,
    if (!p.battery) "Battery: Unrestricted" else null,
).joinToString(", ")

/**
 * A red notice at the top of Settings while something Ambient needs is switched off (ColorOS Phone
 * Manager may turn Accessibility off by itself). Tap it to open the setup guide; the × hides it
 * until a different permission goes missing.
 */
@Composable
private fun PermissionWarning(missing: String, onFix: () -> Unit, onDismiss: () -> Unit) {
    val red = Color(0xFFE5483B)
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PageDefaults.CardGutter)
            .padding(bottom = PageDefaults.GroupSpacing)
            .background(red.copy(alpha = 0.16f), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .clickable { onFix() },
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(start = 14.dp).size(width = 4.dp, height = 44.dp).background(red, androidx.compose.foundation.shape.RoundedCornerShape(2.dp)))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 14.dp)) {
            Text(text = "Ambient can't work right now", color = red, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            Text(text = "Off: $missing. Phone Manager may have switched it off. Tap to fix.", fontSize = 13.sp)
        }
        Box(
            Modifier.size(48.dp).clickable { onDismiss() },
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            Text(text = "✕", color = red, fontSize = 16.sp)
        }
    }
}

// ---------------------------------------------------------------- unlock choice

/** Face and Fingerprint, or Fingerprint Only (ColorOS face unlock is not visible to apps, so the user picks). */
@Composable
private fun UnlockChoice() {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(Biometrics.mode(ctx)) }
    RadioButtonPreference(
        title = "Face and Fingerprint",
        summary = "Raising the phone or tapping Ambient starts the face scan. Touching the fingerprint area scans your finger instead.",
        selected = mode == Biometrics.FACE,
        onClick = { mode = Biometrics.FACE; Biometrics.mode(ctx, mode) },
        cardListPosition = cardListPositionOf(0, 2),
    )
    RadioButtonPreference(
        title = "Fingerprint Only",
        summary = "Tapping or raising just shows the lock screen; nothing asks for your face.",
        selected = mode == Biometrics.FINGER,
        onClick = { mode = Biometrics.FINGER; Biometrics.mode(ctx, mode) },
        cardListPosition = cardListPositionOf(1, 2),
    )
}

// ---------------------------------------------------------------- setup guide

private fun openPhoneManager(ctx: Context) {
    for (pkg in listOf("com.coloros.phonemanager", "com.oplus.phonemanager", "com.oppo.safe")) {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: continue
        try { ctx.startActivity(i); return } catch (_: Exception) {}
    }
    open(ctx, Intent(Settings.ACTION_SETTINGS))
}

@Composable
private fun GuidePage(tick: Int, done: () -> Unit) {
    val ctx = LocalContext.current
    val perms = remember(tick) { readPerms(ctx) }
    val pkgUri = Uri.parse("package:" + ctx.packageName)
    val appInfo = { open(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)) }
    fun st(ok: Boolean) = if (ok) "On" else "Set up"
    Page(title = "Set Up Ambient", immersive = true) {
        PageList {
            item { SectionHeader("1  Permissions") }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Notification Access",
                        summary = "To see new notifications. Nothing ever leaves your phone.",
                        statusText = st(perms.listener),
                        cardListPosition = cardListPositionOf(0, 5),
                        onClick = { open(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    )
                    ArrowPreference(
                        title = "Allow Restricted Settings",
                        summary = "Android blocks the next step for apps not from the Play Store. In App Info, tap ⋮ (top right), then Allow restricted settings.",
                        cardListPosition = cardListPositionOf(1, 5),
                        onClick = appInfo,
                    )
                    ArrowPreference(
                        title = "Accessibility",
                        summary = "Lets Ambient appear over the lock screen and wake or lock the screen. It reads nothing on your screen.",
                        statusText = st(perms.a11y),
                        cardListPosition = cardListPositionOf(2, 5),
                        onClick = { open(ctx, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    )
                    ArrowPreference(
                        title = "Battery: Unrestricted",
                        summary = "So the system does not stop Ambient in the background.",
                        statusText = st(perms.battery),
                        cardListPosition = cardListPositionOf(3, 5),
                        onClick = { open(ctx, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri)) },
                    )
                    ArrowPreference(
                        title = "Nearby Devices (optional)",
                        summary = "Only to know when a smartwatch is connected.",
                        statusText = st(perms.bt),
                        cardListPosition = cardListPositionOf(4, 5),
                        onClick = { (ctx as? ComponentActivity)?.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1) },
                    )
                }
            }
            item { SectionHeader("2  Keep ColorOS from blocking it") }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Phone Manager",
                        summary = "Phone Manager may warn about Ambient or switch it off, because it uses Accessibility. If it does, open the warning, choose to trust or allow Ambient, then turn Ambient back on in Accessibility.",
                        cardListPosition = cardListPositionOf(0, 3),
                        onClick = { openPhoneManager(ctx) },
                    )
                    ArrowPreference(
                        title = "Background Activity",
                        summary = "In App Info › Battery usage, turn on Allow background activity and Allow auto launch, so ColorOS does not close Ambient.",
                        cardListPosition = cardListPositionOf(1, 3),
                        onClick = appInfo,
                    )
                    ArrowPreference(
                        title = "System Notification Wake",
                        summary = "Turn off the system's own option that wakes the screen for notifications, so it does not fight Ambient.",
                        cardListPosition = cardListPositionOf(2, 3),
                        onClick = { open(ctx, Intent(Settings.ACTION_DISPLAY_SETTINGS)) },
                    )
                }
            }
            item { SectionHeader("3  How you unlock") }
            item { GroupCard { UnlockChoice() } }
            item { SectionHeader("4  Try it") }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Send Test Notification",
                        cardListPosition = cardListPositionOf(0, 2),
                        onClick = { test(ctx, false) },
                    )
                    ArrowPreference(
                        title = "Done",
                        cardListPosition = cardListPositionOf(1, 2),
                        onClick = done,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- show content

private class AppEntry(val pkg: String, val name: String)

private fun loadApps(ctx: Context): List<AppEntry> {
    val pm = ctx.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(launcher, 0)
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .filter { it.first != ctx.packageName }
        .distinctBy { it.first }
        .map { AppEntry(it.first, it.second) }
        .sortedBy { it.name.lowercase() }
}

@Composable
private fun AppIcon(pkg: String) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { 32.dp.roundToPx() }
    val bmp by produceState<Bitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) { Icons.appIcon(ctx, pkg, px) }
    }
    Box(Modifier.size(32.dp)) {
        bmp?.let { Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun ContentPage(back: () -> Unit) {
    val ctx = LocalContext.current
    var show by remember { mutableStateOf(P.on(ctx, P.CONTENT)) }
    var all by remember { mutableStateOf(P.on(ctx, P.CONTENT_ALL)) }
    var off by remember { mutableStateOf(P.contentOff(ctx).toSet()) }
    var query by rememberSaveable { mutableStateOf("") }
    val sysAll = remember { Privacy.hidesAll(ctx) }
    val sysApps = remember { Privacy.hiddenApps(ctx) }
    val apps by produceState<List<AppEntry>>(emptyList()) {
        value = withContext(Dispatchers.IO) { loadApps(ctx) }
    }

    Page(title = "Show Content", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    SwitchPreference(
                        checked = show,
                        onCheckedChange = { show = it; P.set(ctx, P.CONTENT, it) },
                        title = "Show Content",
                        summary = if (sysAll) "Android hides notification content on your lock screen, so Ambient does too"
                            else "Message text under the title. Apps whose content Android hides on the lock screen stay hidden",
                        cardListPosition = cardListPositionOf(0, 1),
                    )
                }
            }
            if (show) {
                item {
                    GroupCard {
                        SwitchPreference(
                            checked = all,
                            onCheckedChange = { all = it; P.set(ctx, P.CONTENT_ALL, it) },
                            title = "All Apps",
                            summary = if (all) "Turn off to choose apps" else "Only the apps turned on below",
                            cardListPosition = cardListPositionOf(0, 1),
                        )
                    }
                }
            }
            if (show && !all) {
                item {
                    TextInput(
                        value = query,
                        onValueChange = { query = it },
                        label = "Search",
                        showClearButton = true,
                        modifier = Modifier
                            .padding(horizontal = PageDefaults.CardGutter)
                            .padding(bottom = PageDefaults.GroupSpacing),
                    )
                }
                val q = query.trim()
                val list = if (q.isEmpty()) apps else apps.filter { it.name.contains(q, ignoreCase = true) }
                itemsIndexed(list, key = { _, a -> a.pkg }) { i, a ->
                    val pos = cardListPositionOf(i, list.size)
                    val forced = sysAll || a.pkg in sysApps
                    LazyGroupRow(position = pos) {
                        SwitchPreference(
                            checked = !forced && a.pkg !in off,
                            enabled = !forced,
                            summary = if (forced) "Hidden by Android" else null,
                            onCheckedChange = { on ->
                                P.contentFor(ctx, a.pkg, on)
                                off = P.contentOff(ctx).toSet()
                            },
                            title = a.name,
                            startAction = { AppIcon(a.pkg) },
                            cardListPosition = pos,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- icon packs

@Composable
private fun PacksPage(back: () -> Unit) {
    val ctx = LocalContext.current
    var cur by remember { mutableStateOf(P.iconPack(ctx)) }
    val packs by produceState<List<Pair<String, String>>>(emptyList()) {
        value = withContext(Dispatchers.IO) { Icons.listPacks(ctx).map { it.key to it.value } }
    }
    val rows = listOf("" to "None") + packs
    Page(title = "Icon Pack", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    rows.forEachIndexed { i, (pkg, name) ->
                        val icon: (@Composable () -> Unit)? = if (pkg.isEmpty()) null else { { AppIcon(pkg) } }
                        RadioButtonPreference(
                            title = name,
                            selected = pkg == cur,
                            onClick = { cur = pkg; P.iconPack(ctx, pkg) },
                            startAction = icon,
                            cardListPosition = cardListPositionOf(i, rows.size),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- icon shape

private val SHAPES = listOf("squircle" to "Squircle", "circle" to "Circle", "rounded" to "Rounded Square", "original" to "Original")

@Composable
private fun ShapePage(back: () -> Unit) {
    val ctx = LocalContext.current
    var cur by remember { mutableStateOf(P.iconShape(ctx)) }
    Page(title = "Icon Shape", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    SHAPES.forEachIndexed { i, (key, name) ->
                        RadioButtonPreference(
                            title = name,
                            summary = if (key == "original") "As each app draws it" else null,
                            selected = key == cur,
                            startAction = { ShapeGlyph(key) },
                            onClick = { cur = key; P.iconShape(ctx, key) },
                            cardListPosition = cardListPositionOf(i, SHAPES.size),
                        )
                    }
                }
            }
        }
    }
}

/** A thin outline of an icon shape; Original is dashed (every app draws its own). */
@Composable
private fun ShapeGlyph(key: String) {
    val col = (if (LocalIsDarkTheme.current) Color.White else Color.Black).copy(alpha = 0.78f)
    Canvas(Modifier.size(24.dp)) {
        val s = size.minDimension
        val w = 1.6.dp.toPx()
        val inner = s - w
        if (key == "original") {
            drawRoundRect(
                color = col,
                topLeft = Offset(w / 2, w / 2),
                size = Size(inner, inner),
                cornerRadius = CornerRadius(s * 0.2f),
                style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.15f, s * 0.11f))),
            )
        } else {
            val path = Icons.shapePath(key, inner.roundToInt()).asComposePath()
            translate(w / 2, w / 2) { drawPath(path, col, style = Stroke(width = w)) }
        }
    }
}

// ---------------------------------------------------------------- fine tuning

private class Tune(val key: String, val title: String, val min: Int, val max: Int, val step: Int, val fmt: (Int) -> String)

private val TUNE_GROUPS: List<Pair<String, List<Tune>>> = listOf(
    "Blurred Background" to listOf(
        Tune(P.T_BLUR, "Blur Strength", 0, 60, 1) { "$it dp" },
        Tune(P.T_DARK, "Darkness", 0, 100, 1) { "$it%" },
    ),
    "Vignette" to listOf(
        Tune(P.T_VIG_EDGE, "Edge Darkness", 0, 100, 1) { "$it%" },
        Tune(P.T_VIG_WIDTH, "Width", 0, 300, 5) { "${it / 10}.${it % 10}% of screen" },
        Tune(P.T_VIG_CURVE, "Falloff", 5, 40, 1) { "${it / 10}.${it % 10}" },
    ),
    "Behind Noctis" to listOf(
        Tune(P.T_N_BLUR, "Blur Strength", 0, 30, 1) { "$it dp" },
        Tune(P.T_N_DIM, "Dim", 0, 100, 1) { "$it%" },
    ),
    "Layout and Motion" to listOf(
        Tune(P.T_GAP, "Icon to Text Spacing", 0, 48, 1) { "$it dp" },
        Tune(P.T_IN, "Appear Duration", 150, 1500, 10) { "$it ms" },
        Tune(P.T_OUT, "Dismiss on Timeout", 100, 1500, 10) { "$it ms" },
        Tune(P.T_TOUCH, "Dismiss on Touch", 100, 1500, 10) { "$it ms" },
    ),
)

@Composable
private fun TuningPage(back: () -> Unit) {
    val ctx = LocalContext.current
    var gen by remember { mutableIntStateOf(0) }   // bumped by Reset to re-read every value
    var ver by remember { mutableIntStateOf(0) }   // bumped by every slider move: redraws the preview
    var askReset by remember { mutableStateOf(false) }
    if (askReset) Confirm("Reset Fine Tuning?", "Every Fine Tuning value goes back to its default.", "Reset", { P.resetTuning(ctx); gen++ }) { askReset = false }
    // Behind Noctis its own blur and dim are used instead of the Blurred Background ones
    val noctisWall = remember {
        try { android.app.WallpaperManager.getInstance(ctx).wallpaperInfo?.packageName == "voidzen.aem" } catch (_: Throwable) { false }
    }
    Page(title = "Fine Tuning", onBack = back, immersive = true) {
        PageList {
            item { AmbientPreview(ver + gen * 1000, noctisWall) }
            TUNE_GROUPS.forEach { (group, tunes) ->
                val note = when (group) {
                    "Blurred Background" -> if (noctisWall) "  ·  not used, Noctis is your wallpaper" else "  ·  in use"
                    "Behind Noctis" -> if (noctisWall) "  ·  in use" else "  ·  only with Noctis"
                    else -> ""
                }
                item { SectionHeader(group + note) }
                item {
                    GroupCard {
                        tunes.forEachIndexed { i, t ->
                            var v by remember(t.key, gen) { mutableIntStateOf(P.tune(ctx, t.key)) }
                            SliderPreference(
                                value = v.toFloat(),
                                onValueChange = {
                                    val nv = (it / t.step).roundToInt() * t.step
                                    if (nv != v) { tick(ctx); ver++ }
                                    v = nv
                                    P.tune(ctx, t.key, v)
                                },
                                title = t.title,
                                valueText = t.fmt(v),
                                valueRange = t.min.toFloat()..t.max.toFloat(),
                                steps = ((t.max - t.min) / t.step - 1).coerceAtMost(100),
                                cardListPosition = cardListPositionOf(i, tunes.size),
                            )
                        }
                    }
                }
            }
            item {
                GroupCard {
                    TestRows(0, TESTS.size + 1)
                    ArrowPreference(
                        title = "Reset to Defaults",
                        cardListPosition = cardListPositionOf(TESTS.size, TESTS.size + 1),
                        onClick = { askReset = true },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- updates

@Composable
private fun UpdatesPage(back: () -> Unit, tick: Int) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val current = remember { Updater.current(ctx) }
    var gen by remember { mutableIntStateOf(0) }   // re-read the saved check after each check
    val latest = remember(gen) { Updater.latest(ctx) }
    val notes = remember(gen) { Updater.notes(ctx) }
    val checked = remember(gen) { Updater.checked(ctx) }
    val available = remember(gen) { Updater.available(ctx) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    var auto by remember { mutableStateOf(Updater.auto(ctx)) }
    var notifyAsked by remember { mutableIntStateOf(0) }

    fun check() {
        if (busy) return
        busy = true; status = "Checking…"
        scope.launch {
            val r = withContext(Dispatchers.IO) { Updater.check(ctx) }
            gen++
            status = when {
                r == null -> "Couldn't check"
                Updater.newer(r, current) -> "Update available"
                else -> "Up to date"
            }
            busy = false
        }
    }

    fun install() {
        if (busy) return
        busy = true; progress = "Downloading…"
        scope.launch {
            val f = withContext(Dispatchers.IO) { Updater.download(ctx) { p -> if (p >= 0) progress = "$p%" } }
            progress = if (f == null) "Download failed" else (withContext(Dispatchers.IO) { Updater.install(ctx, f) } ?: "Installing…")
            busy = false
        }
    }

    Page(title = "Updates", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    ArrowPreference(title = "Installed", statusText = current, startAction = tile(COUIIcons.Ok, 0xFF34C759), cardListPosition = cardListPositionOf(0, 2))
                    ArrowPreference(
                        title = "Latest",
                        startAction = tile(COUIIcons.Update, 0xFF0A84FF),
                        statusText = latest ?: "Not checked yet",
                        summary = if (checked > 0) "Checked " + android.text.format.DateUtils.getRelativeTimeSpanString(checked) else null,
                        cardListPosition = cardListPositionOf(1, 2),
                    )
                }
            }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Check Now",
                        startAction = tile(COUIIcons.Refresh, 0xFF0A84FF),
                        statusText = status,
                        cardListPosition = cardListPositionOf(0, 2),
                        onClick = { check() },
                    )
                    ArrowPreference(
                        title = if (available) "Download and Install $latest" else "Download and Install",
                        startAction = tile(COUIIcons.Download, 0xFF30B0C7),
                        summary = if (available) "Downloads inside Ambient, checks it is signed with Ambient's key, then Android asks you to confirm." else "No update to install.",
                        statusText = progress,
                        enabled = available && !busy,
                        cardListPosition = cardListPositionOf(1, 2),
                        onClick = { install() },
                    )
                }
            }
            if (available && notes.isNotBlank()) {
                item { SectionHeader("What's new in $latest") }
                item {
                    GroupCard {
                        Text(text = notes.trim(), fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            item { SectionHeader("Automatic Check") }
            item {
                GroupCard {
                    val canNotify = remember(gen, notifyAsked, tick) { Updater.canNotify(ctx) }
                    ArrowPreference(
                        title = "Update Notifications",
                        startAction = tile(COUIIcons.Alarm, 0xFFFF3B30),
                        summary = "One notification when an automatic check finds a new version.",
                        statusText = if (canNotify) "On" else "Allow",
                        cardListPosition = cardListPositionOf(0, 1),
                        onClick = if (canNotify) null else ({
                            (ctx as? ComponentActivity)?.requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 2)
                            notifyAsked++
                        }),
                    )
                }
            }
            item {
                GroupCard {
                    val modes = listOf("off" to "Off", "1" to "Every Day", "2" to "Every 2 Days", "5" to "Every 5 Days", "7" to "Every Week")
                    modes.forEachIndexed { i, (key, name) ->
                        RadioButtonPreference(
                            title = name,
                            summary = if (i == 0) "Only when you tap Check Now" else null,
                            selected = auto == key,
                            onClick = { auto = key; Updater.auto(ctx, key) },
                            cardListPosition = cardListPositionOf(i, modes.size),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- live preview

/** A small ambient screen drawn with the current Fine Tuning values (blur, darkness, vignette, sizes, spacing). */
@Composable
private fun AmbientPreview(ver: Int, noctis: Boolean) {
    val ctx = LocalContext.current
    val conf = androidx.compose.ui.platform.LocalConfiguration.current
    val sw = conf.screenWidthDp.toFloat()
    val sh = conf.screenHeightDp.toFloat() + 80f   // + system bars: the ambient layer is full screen
    val pw = 150f
    val s = pw / sw
    val ph = sh * s
    val v = remember(ver) {
        floatArrayOf(
            P.tune(ctx, if (noctis) P.T_N_BLUR else P.T_BLUR).toFloat(),
            P.tune(ctx, if (noctis) P.T_N_DIM else P.T_DARK) / 100f,
            P.tune(ctx, P.T_VIG_EDGE) / 100f,
            P.tune(ctx, P.T_VIG_WIDTH) / 1000f,
            P.tune(ctx, P.T_VIG_CURVE) / 10f,
            P.iconSize(ctx) / 100f * P.ICON_BASE,
            P.textSize(ctx) / 100f * P.TEXT_BASE,
            P.tune(ctx, P.T_GAP).toFloat(),
        )
    }
    val wall = remember {
        try {
            val wc = android.app.WallpaperManager.getInstance(ctx).getWallpaperColors(android.app.WallpaperManager.FLAG_LOCK)
                ?: android.app.WallpaperManager.getInstance(ctx).getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
            listOfNotNull(wc?.primaryColor, wc?.secondaryColor, wc?.tertiaryColor).map { Color(it.toArgb()) }
        } catch (_: Throwable) { emptyList() }
    }.ifEmpty { listOf(Color(0xFF6E56CF), Color(0xFF1E9E8F), Color(0xFFE0703A)) }
    val iconPx = with(LocalDensity.current) { (112f * v[5] * s).dp.roundToPx().coerceAtLeast(8) }
    val icon = remember(iconPx) {
        val pkg = listOf("com.whatsapp", "org.telegram.messenger", "com.google.android.apps.messaging")
            .firstOrNull { ctx.packageManager.getLaunchIntentForPackage(it) != null } ?: ctx.packageName
        Icons.appIcon(ctx, pkg, iconPx).asImageBitmap()
    }
    val iconDp = 112f * v[5] * s
    val frameDp = iconDp + v[7] * v[5] * s
    Box(Modifier.fillMaxWidth().padding(bottom = PageDefaults.GroupSpacing), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Box(
            Modifier
                .size(pw.dp, ph.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .background(Color.Black),
        ) {
            // the lock screen behind, blurred
            Canvas(Modifier.fillMaxSize().then(if (v[0] > 0f) Modifier.androidxBlur((v[0] * s).dp) else Modifier)) {
                drawRect(wall[0])
                drawCircle(wall.getOrElse(1) { wall[0] }, size.width * 0.55f, androidx.compose.ui.geometry.Offset(size.width * 0.2f, size.height * 0.3f))
                drawCircle(wall.getOrElse(2) { wall[0] }, size.width * 0.5f, androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.72f))
                drawRect(Color.Black.copy(alpha = 0.15f))
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = v[1])))
            // vignette: brightness kept at the edge = 1 - edge darkness, eased back over the width
            Canvas(Modifier.fillMaxSize()) {
                val base = 1f - v[2]
                val len = v[3] * size.width
                fun stops(b: Float, extent: Float): Array<Pair<Float, Color>> = Array(9) { i ->
                    val t = i / 8f
                    val e = 1f - Math.pow((1f - t).toDouble(), v[4].toDouble()).toFloat()
                    (t * len / extent).coerceIn(0f, 1f) to Color.Black.copy(alpha = (1f - (b + (1f - b) * e)).coerceIn(0f, 1f))
                }
                if (len > 0f) {
                    val w = size.width; val h = size.height
                    drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(*stops(base, w), startX = 0f, endX = w))
                    drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(*stops(base, w), startX = w, endX = 0f))
                    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(*stops(base, h), startY = 0f, endY = h))
                    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(*stops((base - 0.1f).coerceAtLeast(0f), h), startY = h, endY = 0f))
                }
            }
            // icon centred at 44% of the height, text below
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxWidth().padding(top = (ph * 0.44f - frameDp / 2f).coerceAtLeast(0f).dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(width = pw.dp, height = frameDp.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(iconDp.dp))
                }
                Text(text = "Hello from Ambient!", color = Color.White, fontSize = (16f * v[6] * s).sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, maxLines = 1)
                Text(text = "This is a test notification.", color = Color(0xFFA1A1A6), fontSize = (14f * v[6] * s).sp, maxLines = 2)
            }
        }
    }
}

private fun Modifier.androidxBlur(r: androidx.compose.ui.unit.Dp): Modifier = this.blur(r)

// ---------------------------------------------------------------- advanced

@Composable
private fun AdvancedPage(back: () -> Unit, go: (Screen) -> Unit, resetAll: () -> Unit) {
    var askReset by remember { mutableStateOf(false) }
    var backupState by remember { mutableStateOf<String?>(null) }
    var importState by remember { mutableStateOf<String?>(null) }
    val ctx0 = LocalContext.current
    val exportL = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) backupState = if (Backup.write(ctx0, uri)) "Saved" else "Failed" }
    val importL = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) importState = if (Backup.read(ctx0, uri)) "Imported" else "Not an Ambient backup" }
    if (askReset) Confirm("Reset App Settings?", "Every setting and Fine Tuning value goes back to its default, and the setup guide shows again.", "Reset", resetAll) { askReset = false }
    val ctx = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    Page(title = "Advanced", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    PrefSwitch("Hide Icon and Profile Picture", P.HIDE_ICON, cardListPositionOf(0, 3), icon = tile(COUIIcons.Hide, 0xFF8E8E93))
                    PrefSwitch(
                        "Classic Mode", P.CLASSIC, cardListPositionOf(1, 3), icon = tile(COUIIcons.Theme, 0xFFAF52DE),
                        summary = "A full-screen window instead of a layer over the lock screen. Face and fingerprint unlock then wait until it is dismissed.",
                    )
                    PrefSwitch(
                        "Debug Logging", P.DEBUG, cardListPositionOf(2, 3), icon = tile(COUIIcons.Report, 0xFFFF9500),
                        summary = "Only app names and events, never what a notification says. Erased when turned off.",
                    ) { on -> if (!on) P.clearLog(ctx) }
                }
            }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Fine Tuning",
                        startAction = tile(COUIIcons.Tune, 0xFF0A84FF),
                        summary = "Blur, vignette, spacing and animation numbers",
                        cardListPosition = cardListPositionOf(0, 1),
                        onClick = { go(Screen.Tuning) },
                    )
                }
            }
            item { SectionHeader("Unlock") }
            item { GroupCard { UnlockChoice() } }
            item {
                GroupCard {
                    PrefSwitch(
                        "Tap Icon to Open", P.TAP_OPEN, cardListPositionOf(0, 2), icon = tile(COUIIcons.Unlock, 0xFF34C759),
                        summary = "Tapping the app icon or photo unlocks (face, fingerprint or PIN) and opens that notification: the chat, the video... Tapping anywhere else just dismisses.",
                    )
                    PrefSwitch("Slider Haptics", P.SLIDER_HAPTIC, cardListPositionOf(1, 2), icon = tile(COUIIcons.Phone, 0xFF5E5CE6), summary = "A light tick for each slider step.")
                }
            }
            item {
                GroupCard {
                    ArrowPreference(
                        title = "Show Setup Guide",
                        startAction = tile(COUIIcons.Help, 0xFF30B0C7),
                        cardListPosition = cardListPositionOf(0, 4),
                        onClick = { go(Screen.Guide) },
                    )
                    ArrowPreference(
                        title = "Back Up Settings",
                        startAction = tile(COUIIcons.UploadCloud, 0xFF0A84FF),
                        summary = "Save every setting and Fine Tuning value to a file",
                        statusText = backupState,
                        cardListPosition = cardListPositionOf(1, 4),
                        onClick = { exportL.launch("ambient-settings.json") },
                    )
                    ArrowPreference(
                        title = "Import Backup",
                        startAction = tile(COUIIcons.Import, 0xFF0A84FF),
                        statusText = importState,
                        cardListPosition = cardListPositionOf(2, 4),
                        onClick = { importL.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    )
                    ArrowPreference(
                        title = "Reset App Settings",
                        startAction = tile(COUIIcons.Reset, 0xFFFF3B30),
                        summary = "Every setting back to its default",
                        cardListPosition = cardListPositionOf(3, 4),
                        onClick = { askReset = true },
                    )
                }
            }
            item { SectionHeader("Log") }
            item {
                GroupCard {
                    ArrowPreference(title = "Show Log", startAction = tile(COUIIcons.Notes, 0xFF8E8E93), cardListPosition = cardListPositionOf(0, 3), onClick = { go(Screen.Log) })
                    ArrowPreference(
                        title = "Copy Log",
                        startAction = tile(COUIIcons.Copy, 0xFF8E8E93),
                        statusText = if (copied) "Copied" else null,
                        cardListPosition = cardListPositionOf(1, 3),
                        onClick = {
                            val cm = ctx.getSystemService(ClipboardManager::class.java)
                            cm.setPrimaryClip(ClipData.newPlainText("Ambient log", P.readLog(ctx)))
                            copied = true
                        },
                    )
                    ArrowPreference(
                        title = "Clear Log",
                        startAction = tile(COUIIcons.Delete, 0xFFFF3B30),
                        statusText = if (cleared) "Cleared" else null,
                        cardListPosition = cardListPositionOf(2, 3),
                        onClick = { P.clearLog(ctx); cleared = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun LogPage(back: () -> Unit) {
    val ctx = LocalContext.current
    val log = remember { P.readLog(ctx) }
    Page(title = "Log", onBack = back, immersive = true) {
        PageList {
            item {
                GroupCard {
                    Text(
                        text = log.ifEmpty { "Empty. Turn on Debug Logging, then wait for a notification." },
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
