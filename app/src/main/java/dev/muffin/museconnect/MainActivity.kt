package dev.muffin.museconnect

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/** 画面状態と操作ロジック。Miuix / Material 両 UI から共有する。 */
class AppHolder(
    private val context: Context,
    private val scope: CoroutineScope,
    private val prefs: Prefs,
) {
    var tab by mutableStateOf(Tab.HOME)
    var uiStyle by mutableStateOf(prefs.uiStyle)
    var colorStyle by mutableStateOf(prefs.colorStyle)
    var themeMode by mutableStateOf(prefs.themeMode)
    var port by mutableStateOf(prefs.port)
    var status by mutableStateOf(Status())
    var busy by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)

    val listening: Boolean get() = status.listening == true

    fun updateUiStyle(style: UiStyle) {
        uiStyle = style
        prefs.uiStyle = style
    }

    fun updateColorStyle(style: ColorStyle) {
        colorStyle = style
        prefs.colorStyle = style
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.themeMode = mode
    }

    fun refresh(full: Boolean = true) {
        scope.launch { status = fetchStatus(context, port, full, status) }
    }

    /** adbd 再起動直後は判定が不安定なため、目標状態になるまでリトライして確認する。 */
    private suspend fun awaitListening(target: Boolean): Boolean {
        repeat(8) {
            delay(700)
            status = fetchStatus(context, port, full = false, previous = status)
            if (status.listening == target) return true
        }
        status = fetchStatus(context, port, full = true, previous = status)
        return status.listening == target
    }

    fun toggle(target: Boolean) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            val result = setAdbTcp(target, port)
            val reached = awaitListening(target)
            status = fetchStatus(context, port, full = true, previous = status)
            busy = false
            message = when {
                result.timedOut -> context.getString(R.string.msg_timeout)
                status.rootAvailable != true -> context.getString(R.string.msg_no_root)
                reached && target -> context.getString(R.string.msg_opened, port)
                reached && !target -> context.getString(R.string.msg_closed, port)
                else -> context.getString(R.string.msg_toggle_unconfirmed, result.exitCode, result.output)
            }
        }
    }

    /** ポート変更。バリデーションと競合チェックを行い、開いている場合は新ポートで開き直す。 */
    fun changePort(newPort: Int) {
        if (busy) return
        if (newPort == port) return
        busy = true
        message = null
        scope.launch {
            val wasListening = listening
            val propPort = status.propValue.toIntOrNull()
            // adbd 自身が開いているポートは競合扱いしない
            val conflict = newPort != propPort &&
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { isPortInUse(newPort) }
            if (conflict) {
                busy = false
                message = context.getString(R.string.msg_port_in_use, newPort)
                return@launch
            }
            port = newPort
            prefs.port = newPort
            if (wasListening) {
                val result = setAdbTcp(true, newPort)
                val reached = awaitListening(true)
                status = fetchStatus(context, port, full = true, previous = status)
                busy = false
                message = when {
                    result.timedOut -> context.getString(R.string.msg_timeout)
                    status.rootAvailable != true -> context.getString(R.string.msg_no_root)
                    reached -> context.getString(R.string.msg_port_reopened, newPort)
                    else -> context.getString(R.string.msg_toggle_unconfirmed, result.exitCode, result.output)
                }
            } else {
                status = fetchStatus(context, port, full = false, previous = status)
                busy = false
                message = context.getString(R.string.msg_port_saved, newPort)
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MuseConnectApp() }
    }
}

@Composable
fun MuseConnectApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val holder = remember { AppHolder(context.applicationContext, scope, Prefs(context.applicationContext)) }

    LaunchedEffect(Unit) { holder.refresh(full = true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) holder.refresh(full = true)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 状態の自動更新（軽量ポーリング、su は叩かない）
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            if (!holder.busy) holder.refresh(full = false)
        }
    }

    val dark = when (holder.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    when (holder.uiStyle) {
        UiStyle.MIUIIX -> {
            val controller = remember(holder.themeMode, holder.colorStyle) {
                val green = holder.colorStyle == ColorStyle.KERNELSU_GREEN
                ThemeController(
                    when (holder.themeMode) {
                        ThemeMode.SYSTEM ->
                            if (green) ColorSchemeMode.System else ColorSchemeMode.MonetSystem
                        ThemeMode.LIGHT ->
                            if (green) ColorSchemeMode.Light else ColorSchemeMode.MonetLight
                        ThemeMode.DARK ->
                            if (green) ColorSchemeMode.Dark else ColorSchemeMode.MonetDark
                    },
                    keyColor = if (green) Color(0xFF36D167) else Color(0xFF3482FF),
                )
            }
            MiuixTheme(controller = controller) {
                MiuixShell(holder, dark)
            }
        }
        UiStyle.MATERIAL -> MaterialShell(holder, dark)
    }
}

/** ヘルプのセクション（タイトル・本文のリソース ID）。本文はポート番号を埋め込む。 */
val helpSections: List<Pair<Int, Int>> = listOf(
    R.string.help_overview_title to R.string.help_overview_body,
    R.string.help_steps_title to R.string.help_steps_body,
    R.string.help_root_title to R.string.help_root_body,
    R.string.help_wireless_title to R.string.help_wireless_body,
    R.string.help_security_title to R.string.help_security_body,
)
