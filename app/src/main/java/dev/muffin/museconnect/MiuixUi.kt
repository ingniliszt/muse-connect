package dev.muffin.museconnect

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.isDynamicColor
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun MiuixShell(holder: AppHolder, dark: Boolean) {
    var showCloseConfirm by remember { mutableStateOf(false) }
    var showPortDialog by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = when (holder.tab) {
                    Tab.HOME -> stringResource(R.string.app_name)
                    Tab.SETTINGS -> stringResource(R.string.tab_settings)
                    Tab.HELP -> stringResource(R.string.help_title)
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = holder.tab == Tab.HOME,
                    onClick = { holder.tab = Tab.HOME },
                    icon = Icons.Filled.Home,
                    label = stringResource(R.string.tab_home),
                )
                NavigationBarItem(
                    selected = holder.tab == Tab.SETTINGS,
                    onClick = { holder.tab = Tab.SETTINGS },
                    icon = Icons.Filled.Settings,
                    label = stringResource(R.string.tab_settings),
                )
                NavigationBarItem(
                    selected = holder.tab == Tab.HELP,
                    onClick = { holder.tab = Tab.HELP },
                    icon = Icons.Filled.Info,
                    label = stringResource(R.string.tab_help),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = innerPadding,
        ) {
            item {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (holder.tab) {
                        Tab.HOME -> MiuixHome(
                            holder = holder,
                            dark = dark,
                            onCloseRequest = { showCloseConfirm = true },
                        )
                        Tab.SETTINGS -> MiuixSettings(
                            holder = holder,
                            onPortClick = { showPortDialog = true },
                            onLicensesClick = { showLicenses = true },
                        )
                        Tab.HELP -> MiuixHelp(holder)
                    }
                }
            }
        }
    }

    if (showCloseConfirm) {
        MiuixConfirmDialog(
            title = stringResource(R.string.confirm_close_title),
            body = stringResource(R.string.confirm_close_body, holder.port),
            okText = stringResource(R.string.confirm_close_ok),
            onDismiss = { showCloseConfirm = false },
            onOk = {
                showCloseConfirm = false
                holder.toggle(false)
            },
        )
    }
    if (showPortDialog) {
        MiuixPortDialog(
            currentPort = holder.port,
            onDismiss = { showPortDialog = false },
            onSubmit = { newPort ->
                showPortDialog = false
                holder.changePort(newPort)
            },
        )
    }
    if (showLicenses) {
        MiuixConfirmDialog(
            title = stringResource(R.string.licenses_title),
            body = stringResource(R.string.licenses_body),
            okText = stringResource(R.string.ok),
            showCancel = false,
            onDismiss = { showLicenses = false },
            onOk = { showLicenses = false },
        )
    }
}

@Composable
private fun MiuixHome(holder: AppHolder, dark: Boolean, onCloseRequest: () -> Unit) {
    val status = holder.status
    val listening = holder.listening

    MiuixStatusCard(holder = holder, dark = dark)

    // メイン操作：大きなアクションカード
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = if (listening) colorScheme.surfaceContainer else colorScheme.primary,
            contentColor = if (listening) colorScheme.onSurfaceContainer else colorScheme.onPrimary,
        ),
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = {
            if (!holder.busy) {
                if (listening) onCloseRequest() else holder.toggle(true)
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        holder.busy -> stringResource(R.string.action_busy)
                        listening -> stringResource(R.string.action_close_title)
                        else -> stringResource(R.string.action_open_title)
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (listening) {
                        stringResource(R.string.action_close_summary, holder.port)
                    } else {
                        stringResource(R.string.action_open_summary, holder.port)
                    },
                    fontSize = 14.sp,
                )
            }
            if (listening) {
                ErrorCircleIcon(
                    modifier = Modifier.size(40.dp),
                    tint = colorScheme.onSurfaceContainer,
                )
            } else {
                CheckCircleIcon(
                    modifier = Modifier.size(40.dp),
                    tint = colorScheme.onPrimary,
                )
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = stringResource(R.string.recheck),
            summary = stringResource(R.string.recheck_summary),
            onClick = { holder.refresh(full = true) },
        )
    }

    if (holder.message != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = holder.message!!,
                modifier = Modifier.padding(16.dp),
                style = MiuixTheme.textStyles.body2,
                color = colorScheme.onSurface,
            )
        }
    }

    MiuixInfoCards(holder)
    @Suppress("UNUSED_EXPRESSION") status
}

/** KernelSU manager HomeMiuix.kt の StatusCard（Working / Not installed）を踏襲 */
@Composable
private fun MiuixStatusCard(holder: AppHolder, dark: Boolean) {
    val status = holder.status
    if (holder.listening) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.defaultColors(
                    color = when {
                        holder.colorStyle == ColorStyle.KERNELSU_GREEN ->
                            if (dark) KsuGreenCardDark else KsuGreenCardLight
                        isDynamicColor -> colorScheme.secondaryContainerVariant
                        dark -> KsuGreenCardDark
                        else -> KsuGreenCardLight
                    },
                    contentColor = if (
                        holder.colorStyle != ColorStyle.KERNELSU_GREEN && isDynamicColor
                    ) {
                        colorScheme.onSecondaryContainerVariant
                    } else {
                        colorScheme.onSurfaceContainer
                    },
                ),
                pressFeedbackType = PressFeedbackType.Tilt,
            ) {
                Box(modifier = Modifier.height(140.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(13.dp, 19.dp),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        CheckCircleIcon(
                            modifier = Modifier.size(118.dp),
                            tint = if (
                                holder.colorStyle != ColorStyle.KERNELSU_GREEN && isDynamicColor
                            ) {
                                colorScheme.primary.copy(alpha = 0.8f)
                            } else {
                                KsuGreenBadge
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp, 10.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        Text(
                            text = holder.port.toString(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp, 14.dp),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.status_open_title),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = if (status.tailscaleIp != null) {
                                    stringResource(
                                        R.string.status_open_summary,
                                        status.tailscaleIp,
                                        holder.port,
                                    )
                                } else {
                                    stringResource(R.string.status_open_summary_no_ip, holder.port)
                                },
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            pressFeedbackType = PressFeedbackType.Tilt,
        ) {
            BasicComponent(
                title = stringResource(R.string.status_closed_title),
                summary = when (status.rootAvailable) {
                    true -> stringResource(R.string.status_closed_summary)
                    false -> stringResource(R.string.status_closed_no_root)
                    null -> stringResource(R.string.status_checking)
                },
                startAction = {
                    ErrorCircleIcon(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(24.dp),
                        tint = colorScheme.onBackground,
                    )
                },
            )
        }
    }
}

/** KernelSU manager HomeMiuix.kt の InfoCard（タイトル＋内容の行）を踏襲 */
@Composable
private fun MiuixInfoCards(holder: AppHolder) {
    val status = holder.status

    @Composable
    fun InfoText(title: String, content: String, bottomPadding: androidx.compose.ui.unit.Dp = 24.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomPadding),
        ) {
            Text(
                text = title,
                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Text(
                text = content,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            InfoText(
                title = stringResource(R.string.info_root),
                content = when (status.rootAvailable) {
                    true -> stringResource(R.string.info_root_ok) +
                        if (status.rootInfo.isNotEmpty()) "\n${status.rootInfo}" else ""
                    false -> stringResource(R.string.info_root_ng)
                    null -> stringResource(R.string.status_checking)
                },
            )
            InfoText(
                title = stringResource(R.string.info_tailscale_ip),
                content = status.tailscaleIp ?: stringResource(R.string.info_tailscale_none),
            )
            InfoText(
                title = stringResource(R.string.info_endpoint),
                content = if (status.tailscaleIp != null) {
                    "${status.tailscaleIp}:${holder.port}"
                } else {
                    "—"
                },
                bottomPadding = 0.dp,
            )
        }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            InfoText(
                title = stringResource(R.string.info_wireless),
                content = when (status.wirelessDebugging) {
                    true -> stringResource(R.string.info_wireless_on)
                    false -> stringResource(R.string.info_wireless_off)
                    null -> stringResource(R.string.info_unknown)
                },
            )
            InfoText(
                title = "service.adb.tcp.port",
                content = status.propValue.ifEmpty { stringResource(R.string.info_prop_unset) },
                bottomPadding = 0.dp,
            )
        }
    }
}

@Composable
private fun MiuixSettings(holder: AppHolder, onPortClick: () -> Unit, onLicensesClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        OverlayDropdownPreference(
            title = stringResource(R.string.settings_ui_style),
            summary = stringResource(R.string.settings_ui_style_summary),
            items = listOf("Miuix", "Material"),
            selectedIndex = if (holder.uiStyle == UiStyle.MATERIAL) 1 else 0,
            onSelectedIndexChange = { index ->
                holder.updateUiStyle(if (index == 1) UiStyle.MATERIAL else UiStyle.MIUIIX)
            },
        )
        OverlayDropdownPreference(
            title = stringResource(R.string.settings_color),
            summary = stringResource(R.string.settings_color_summary),
            items = listOf(
                stringResource(R.string.color_kernelsu_green),
                stringResource(R.string.color_material_monet),
            ),
            selectedIndex = if (holder.colorStyle == ColorStyle.MATERIAL_MONET) 1 else 0,
            onSelectedIndexChange = { index ->
                holder.updateColorStyle(
                    if (index == 1) ColorStyle.MATERIAL_MONET else ColorStyle.KERNELSU_GREEN,
                )
            },
        )
        OverlayDropdownPreference(
            title = stringResource(R.string.settings_theme),
            summary = stringResource(R.string.settings_theme_summary),
            items = listOf(
                stringResource(R.string.theme_system),
                stringResource(R.string.theme_light),
                stringResource(R.string.theme_dark),
            ),
            selectedIndex = holder.themeMode.ordinal,
            onSelectedIndexChange = { index ->
                holder.updateThemeMode(ThemeMode.entries[index])
            },
        )
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = stringResource(R.string.settings_port),
            summary = stringResource(R.string.settings_port_summary, holder.port),
            onClick = onPortClick,
        )
    }
    if (holder.message != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = holder.message!!,
                modifier = Modifier.padding(16.dp),
                style = MiuixTheme.textStyles.body2,
                color = colorScheme.onSurface,
            )
        }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        ArrowPreference(
            title = stringResource(R.string.settings_licenses),
            summary = stringResource(R.string.settings_licenses_summary),
            onClick = onLicensesClick,
        )
        BasicComponent(
            title = stringResource(R.string.settings_about),
            summary = "1.1.1",
        )
    }
}

@Composable
private fun MiuixHelp(holder: AppHolder) {
    helpSections.forEach { (titleRes, bodyRes) ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(titleRes),
                    fontSize = MiuixTheme.textStyles.headline1.fontSize,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(bodyRes, holder.port),
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun MiuixConfirmDialog(
    title: String,
    body: String,
    okText: String,
    showCancel: Boolean = true,
    onDismiss: () -> Unit,
    onOk: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = body,
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (showCancel) {
                        TextButton(
                            text = stringResource(R.string.cancel),
                            onClick = onDismiss,
                        )
                        Spacer(Modifier.size(8.dp))
                    }
                    TextButton(text = okText, onClick = onOk)
                }
            }
        }
    }
}

@Composable
private fun MiuixPortDialog(currentPort: Int, onDismiss: () -> Unit, onSubmit: (Int) -> Unit) {
    var text by remember { mutableStateOf(currentPort.toString()) }
    var error by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.settings_port_dialog_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_port_dialog_body),
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(14.dp))
                TextField(
                    value = text,
                    onValueChange = { value ->
                        text = value.filter { it.isDigit() }.take(5)
                        error = false
                    },
                    label = stringResource(R.string.settings_port_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.msg_port_invalid),
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.error,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(text = stringResource(R.string.cancel), onClick = onDismiss)
                    Spacer(Modifier.size(8.dp))
                    TextButton(
                        text = stringResource(R.string.ok),
                        onClick = {
                            val parsed = text.toIntOrNull()
                            if (parsed == null || parsed !in 1024..65535) {
                                error = true
                            } else {
                                onSubmit(parsed)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun CheckCircleIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.055f
        drawCircle(
            color = tint,
            radius = size.minDimension / 2f - stroke,
            style = Stroke(width = stroke),
        )
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.30f, h * 0.52f), Offset(w * 0.45f, h * 0.67f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.45f, h * 0.67f), Offset(w * 0.72f, h * 0.36f), stroke, StrokeCap.Round)
    }
}

@Composable
fun ErrorCircleIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.09f
        drawCircle(
            color = tint,
            radius = size.minDimension / 2f - stroke,
            style = Stroke(width = stroke),
        )
        val w = size.width
        val h = size.height
        drawLine(tint, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.58f), stroke, StrokeCap.Round)
        drawCircle(tint, radius = stroke * 0.75f, center = Offset(w * 0.5f, h * 0.72f))
    }
}
