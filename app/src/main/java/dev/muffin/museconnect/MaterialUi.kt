package dev.muffin.museconnect

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialShell(holder: AppHolder, dark: Boolean) {
    val context = LocalContext.current
    val green = holder.colorStyle == ColorStyle.KERNELSU_GREEN
    val colorScheme = when {
        green && dark -> darkColorScheme(
            primary = KsuGreenBadge,
            onPrimary = Color(0xFF06351A),
            secondaryContainer = KsuGreenCardDark,
            onSecondaryContainer = Color(0xFFDFFAE4),
        )
        green -> lightColorScheme(
            primary = Color(0xFF178A43),
            onPrimary = Color.White,
            secondaryContainer = KsuGreenCardLight,
            onSecondaryContainer = Color(0xFF0B3D20),
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }

    var showCloseConfirm by remember { mutableStateOf(false) }
    var showPortDialog by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (holder.tab) {
                                Tab.HOME -> stringResource(R.string.app_name)
                                Tab.SETTINGS -> stringResource(R.string.tab_settings)
                                Tab.HELP -> stringResource(R.string.help_title)
                            },
                        )
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = holder.tab == Tab.HOME,
                        onClick = { holder.tab = Tab.HOME },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_home)) },
                    )
                    NavigationBarItem(
                        selected = holder.tab == Tab.SETTINGS,
                        onClick = { holder.tab = Tab.SETTINGS },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_settings)) },
                    )
                    NavigationBarItem(
                        selected = holder.tab == Tab.HELP,
                        onClick = { holder.tab = Tab.HELP },
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_help)) },
                    )
                }
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = innerPadding,
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (holder.tab) {
                            Tab.HOME -> MaterialHome(holder, dark) { showCloseConfirm = true }
                            Tab.SETTINGS -> MaterialSettings(
                                holder = holder,
                                onPortClick = { showPortDialog = true },
                                onLicensesClick = { showLicenses = true },
                            )
                            Tab.HELP -> MaterialHelp(holder)
                        }
                    }
                }
            }
        }

        if (showCloseConfirm) {
            AlertDialog(
                onDismissRequest = { showCloseConfirm = false },
                title = { Text(stringResource(R.string.confirm_close_title)) },
                text = { Text(stringResource(R.string.confirm_close_body, holder.port)) },
                confirmButton = {
                    TextButton(onClick = {
                        showCloseConfirm = false
                        holder.toggle(false)
                    }) { Text(stringResource(R.string.confirm_close_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showCloseConfirm = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            )
        }
        if (showPortDialog) {
            MaterialPortDialog(
                currentPort = holder.port,
                onDismiss = { showPortDialog = false },
                onSubmit = { newPort ->
                    showPortDialog = false
                    holder.changePort(newPort)
                },
            )
        }
        if (showLicenses) {
            AlertDialog(
                onDismissRequest = { showLicenses = false },
                title = { Text(stringResource(R.string.licenses_title)) },
                text = { Text(stringResource(R.string.licenses_body)) },
                confirmButton = {
                    TextButton(onClick = { showLicenses = false }) {
                        Text(stringResource(R.string.ok))
                    }
                },
            )
        }
    }
}

@Composable
private fun MaterialHome(holder: AppHolder, dark: Boolean, onCloseRequest: () -> Unit) {
    val status = holder.status
    val listening = holder.listening
    val colors = MaterialTheme.colorScheme

    // ステータスカード
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                listening && holder.colorStyle == ColorStyle.KERNELSU_GREEN ->
                    if (dark) KsuGreenCardDark else KsuGreenCardLight
                listening -> colors.secondaryContainer
                else -> colors.surfaceVariant
            },
            contentColor = when {
                listening && holder.colorStyle == ColorStyle.KERNELSU_GREEN ->
                    if (dark) KsuGreenCardLight else Color(0xFF0B3D20)
                listening -> colors.onSecondaryContainer
                else -> colors.onSurfaceVariant
            },
        ),
    ) {
        Box(modifier = Modifier.height(140.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (listening) {
                        stringResource(R.string.status_open_title)
                    } else {
                        stringResource(R.string.status_closed_title)
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        listening && status.tailscaleIp != null ->
                            stringResource(R.string.status_open_summary, status.tailscaleIp, holder.port)
                        listening -> stringResource(R.string.status_open_summary_no_ip, holder.port)
                        status.rootAvailable == true -> stringResource(R.string.status_closed_summary)
                        status.rootAvailable == false -> stringResource(R.string.status_closed_no_root)
                        else -> stringResource(R.string.status_checking)
                    },
                    fontSize = 15.sp,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                if (listening) {
                    CheckCircleIcon(
                        modifier = Modifier.size(72.dp),
                        tint = if (holder.colorStyle == ColorStyle.KERNELSU_GREEN) {
                            KsuGreenBadge
                        } else {
                            colors.primary.copy(alpha = 0.8f)
                        },
                    )
                } else {
                    ErrorCircleIcon(
                        modifier = Modifier.size(40.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Text(
                    text = holder.port.toString(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    // メイン操作
    Button(
        onClick = {
            if (!holder.busy) {
                if (listening) onCloseRequest() else holder.toggle(true)
            }
        },
        enabled = !holder.busy,
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when {
                    holder.busy -> stringResource(R.string.action_busy)
                    listening -> stringResource(R.string.action_close_title)
                    else -> stringResource(R.string.action_open_title)
                },
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (listening) {
                    stringResource(R.string.action_close_summary, holder.port)
                } else {
                    stringResource(R.string.action_open_summary, holder.port)
                },
                fontSize = 13.sp,
            )
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.recheck)) },
            supportingContent = { Text(stringResource(R.string.recheck_summary)) },
            modifier = Modifier.fillMaxWidth(),
        )
        // ListItem 自体はクリック不可のため、行全体をボタン化する代わりに明示ボタンを置く
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { holder.refresh(full = true) }) {
                Text(stringResource(R.string.recheck))
            }
        }
    }

    if (holder.message != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = holder.message!!,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    MaterialInfoCards(holder)
}

@Composable
private fun MaterialInfoCards(holder: AppHolder) {
    val status = holder.status

    @Composable
    fun InfoText(title: String, content: String, bottomPadding: androidx.compose.ui.unit.Dp = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomPadding),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun MaterialDropdownRow(
    title: String,
    summary: String,
    items: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = { Text(summary) },
            trailingContent = {
                TextButton(onClick = { expanded = true }) {
                    Text(items.getOrElse(selectedIndex) { "" } + " ▾")
                }
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEachIndexed { index, item ->
                DropdownMenuItem(
                    text = { Text(item) },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun MaterialSettings(
    holder: AppHolder,
    onPortClick: () -> Unit,
    onLicensesClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        MaterialDropdownRow(
            title = stringResource(R.string.settings_ui_style),
            summary = stringResource(R.string.settings_ui_style_summary),
            items = listOf("Miuix", "Material"),
            selectedIndex = if (holder.uiStyle == UiStyle.MATERIAL) 1 else 0,
            onSelected = { index ->
                holder.updateUiStyle(if (index == 1) UiStyle.MATERIAL else UiStyle.MIUIIX)
            },
        )
        MaterialDropdownRow(
            title = stringResource(R.string.settings_color),
            summary = stringResource(R.string.settings_color_summary),
            items = listOf(
                stringResource(R.string.color_kernelsu_green),
                stringResource(R.string.color_material_monet),
            ),
            selectedIndex = if (holder.colorStyle == ColorStyle.MATERIAL_MONET) 1 else 0,
            onSelected = { index ->
                holder.updateColorStyle(
                    if (index == 1) ColorStyle.MATERIAL_MONET else ColorStyle.KERNELSU_GREEN,
                )
            },
        )
        MaterialDropdownRow(
            title = stringResource(R.string.settings_theme),
            summary = stringResource(R.string.settings_theme_summary),
            items = listOf(
                stringResource(R.string.theme_system),
                stringResource(R.string.theme_light),
                stringResource(R.string.theme_dark),
            ),
            selectedIndex = holder.themeMode.ordinal,
            onSelected = { index -> holder.updateThemeMode(ThemeMode.entries[index]) },
        )
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_port)) },
            supportingContent = {
                Text(stringResource(R.string.settings_port_summary, holder.port))
            },
            trailingContent = {
                TextButton(onClick = onPortClick) { Text(holder.port.toString()) }
            },
        )
    }
    if (holder.message != null) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = holder.message!!,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_licenses)) },
            supportingContent = { Text(stringResource(R.string.settings_licenses_summary)) },
            trailingContent = {
                TextButton(onClick = onLicensesClick) { Text("›") }
            },
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_about)) },
            supportingContent = { Text("1.1.1") },
        )
    }
}

@Composable
private fun MaterialHelp(holder: AppHolder) {
    helpSections.forEach { (titleRes, bodyRes) ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(bodyRes, holder.port),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MaterialPortDialog(currentPort: Int, onDismiss: () -> Unit, onSubmit: (Int) -> Unit) {
    var text by remember { mutableStateOf(currentPort.toString()) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_port_dialog_title)) },
        text = {
            Column {
                Text(stringResource(R.string.settings_port_dialog_body))
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        text = value.filter { it.isDigit() }.take(5)
                        error = false
                    },
                    label = { Text(stringResource(R.string.settings_port_label)) },
                    isError = error,
                    supportingText = if (error) {
                        { Text(stringResource(R.string.msg_port_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = text.toIntOrNull()
                if (parsed == null || parsed !in 1024..65535) {
                    error = true
                } else {
                    onSubmit(parsed)
                }
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
