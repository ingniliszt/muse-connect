package dev.muffin.museconnect

import android.content.Context
import android.provider.Settings
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.withContext

const val DEFAULT_PORT = 5555
const val EXIT_TIMEOUT = -2

/** KernelSU manager HomeMiuix.kt の Working ステータスカード色（緑カラー時に固定使用）。 */
val KsuGreenCardLight = Color(0xFFDFFAE4)
val KsuGreenCardDark = Color(0xFF1A3825)
val KsuGreenBadge = Color(0xFF36D167)

enum class UiStyle { MIUIIX, MATERIAL }
/** カラー軸（UI Style とは独立）。デフォルトは KernelSU 緑。 */
enum class ColorStyle { KERNELSU_GREEN, MATERIAL_MONET }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class Tab { HOME, SETTINGS, HELP }

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var uiStyle: UiStyle
        get() = if (sp.getString("ui_style", "miuix") == "material") UiStyle.MATERIAL else UiStyle.MIUIIX
        set(value) = sp.edit().putString("ui_style", if (value == UiStyle.MATERIAL) "material" else "miuix").apply()

    var colorStyle: ColorStyle
        get() = if (sp.getString("color_style", "green") == "monet") ColorStyle.MATERIAL_MONET else ColorStyle.KERNELSU_GREEN
        set(value) = sp.edit().putString(
            "color_style",
            if (value == ColorStyle.MATERIAL_MONET) "monet" else "green",
        ).apply()

    var themeMode: ThemeMode
        get() = when (sp.getInt("theme_mode", 0)) {
            1 -> ThemeMode.LIGHT
            2 -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
        set(value) = sp.edit().putInt(
            "theme_mode",
            when (value) {
                ThemeMode.SYSTEM -> 0
                ThemeMode.LIGHT -> 1
                ThemeMode.DARK -> 2
            },
        ).apply()

    var port: Int
        get() = sp.getInt("port", DEFAULT_PORT).takeIf { it in 1024..65535 } ?: DEFAULT_PORT
        set(value) = sp.edit().putInt("port", value).apply()
}

data class Status(
    val listening: Boolean? = null,
    val rootAvailable: Boolean? = null,
    val rootInfo: String = "",
    val tailscaleIp: String? = null,
    val wirelessDebugging: Boolean? = null,
    val propValue: String = "",
)

data class ShellResult(val exitCode: Int, val output: String) {
    val timedOut: Boolean get() = exitCode == EXIT_TIMEOUT
}

/** su / sh 実行。タイムアウト付き（KernelSU 許可プロンプト放置で固まらないため）。 */
fun runShell(commands: List<String>, useSu: Boolean, timeoutSec: Long = 15): ShellResult {
    return try {
        val process = Runtime.getRuntime().exec(arrayOf(if (useSu) "su" else "sh"))
        val outBuf = StringBuilder()
        val errBuf = StringBuilder()
        val outThread = Thread {
            BufferedReader(InputStreamReader(process.inputStream)).forEachLine { outBuf.appendLine(it) }
        }
        val errThread = Thread {
            BufferedReader(InputStreamReader(process.errorStream)).forEachLine { errBuf.appendLine(it) }
        }
        outThread.start()
        errThread.start()
        process.outputStream.bufferedWriter().use { writer ->
            commands.forEach { writer.write(it + "\n") }
            writer.write("exit\n")
            writer.flush()
        }
        val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            outThread.join(500)
            errThread.join(500)
            return ShellResult(EXIT_TIMEOUT, (outBuf.toString() + errBuf.toString()).trim())
        }
        outThread.join(1000)
        errThread.join(1000)
        ShellResult(process.exitValue(), (outBuf.toString() + errBuf.toString()).trim())
    } catch (e: Exception) {
        ShellResult(-1, e.message ?: e.toString())
    }
}

fun tailscaleIp(): String? {
    return try {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        for (iface in interfaces) {
            if (!iface.isUp) continue
            for (addr in iface.inetAddresses) {
                val ip = addr.hostAddress ?: continue
                if (ip.startsWith("100.")) return ip
            }
        }
        null
    } catch (e: Exception) {
        null
    }
}

/** ワイヤレスデバッグ状態。Settings.Global API で読む（アプリ権限の settings get は空が返るため）。表示のみ、変更しない。 */
fun wirelessDebugging(context: Context): Boolean? {
    return try {
        when (Settings.Global.getInt(context.contentResolver, "adb_wifi_enabled", -1)) {
            1 -> true
            0 -> false
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

/** localhost への接続試行で待ち受けを判定（root 不要の軽量チェック）。 */
fun probeListening(port: Int): Boolean {
    return try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 400)
            true
        }
    } catch (e: Exception) {
        false
    }
}

/** ポートが他プロセスに使われているか（bind 試行）。adbd 自身が開いている場合は呼び出し側で除外する。 */
fun isPortInUse(port: Int): Boolean {
    return try {
        ServerSocket(port).use { }
        false
    } catch (e: Exception) {
        true
    }
}

/**
 * 状態取得。full=true のときだけ su で root 確認と ss 判定を行う。
 * 軽量ポーリング（full=false）では su を叩かず、プロパティ＋接続プローブで判定する
 * （root 未許可時に許可プロンプトを繰り返し出さないため）。
 */
suspend fun fetchStatus(
    context: Context,
    port: Int,
    full: Boolean,
    previous: Status,
): Status = withContext(Dispatchers.IO) {
    val prop = runShell(listOf("getprop service.adb.tcp.port"), useSu = false, timeoutSec = 5).output.trim()
    val wifi = wirelessDebugging(context)
    val ip = tailscaleIp()

    if (!full) {
        return@withContext previous.copy(
            listening = probeListening(port),
            tailscaleIp = ip,
            wirelessDebugging = wifi,
            propValue = prop,
        )
    }

    val rootCheck = runShell(listOf("id"), useSu = true, timeoutSec = 20)
    val rootOk = rootCheck.exitCode == 0 && rootCheck.output.contains("uid=0")

    val listening = if (rootOk) {
        val ss = runShell(listOf("ss -tln"), useSu = true, timeoutSec = 10).output
        ss.lines().any { it.contains(":$port") && it.contains("LISTEN") }
    } else {
        probeListening(port)
    }

    Status(
        listening = listening,
        rootAvailable = rootOk,
        rootInfo = if (rootOk) rootCheck.output.lineSequence().firstOrNull() ?: "" else "",
        tailscaleIp = ip,
        wirelessDebugging = wifi,
        propValue = prop,
    )
}

/** ポート開閉。root で setprop + adbd 再起動のみ。ワイヤレスデバッグには触らない。 */
suspend fun setAdbTcp(enabled: Boolean, port: Int): ShellResult = withContext(Dispatchers.IO) {
    val value = if (enabled) port.toString() else "-1"
    runShell(
        listOf(
            "setprop service.adb.tcp.port $value",
            "stop adbd",
            "start adbd",
        ),
        useSu = true,
        timeoutSec = 20,
    )
}
