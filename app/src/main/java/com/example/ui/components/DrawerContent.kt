package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.PermDeviceInformation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FacebookLanguages
import com.example.data.ProxyRuntimeState
import com.example.data.Z
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.DrawerApiBlue
import com.example.ui.theme.DrawerCheckGreen
import com.example.ui.theme.DrawerFormatActiveGreen
import com.example.ui.theme.DrawerHistoryPurple
import com.example.ui.theme.DrawerMailBlue
import com.example.ui.theme.DrawerNamesOrange
import com.example.ui.theme.DrawerSpeedBrown
import com.example.ui.theme.DrawerTelegramBlue
import com.example.ui.theme.LocalRcPalette
import com.example.ui.theme.SectionCyan
import com.example.ui.theme.SectionGreen
import com.example.viewmodel.MainUiState

@Composable
fun RcDrawerContent(
    state: MainUiState,
    proxyState: ProxyRuntimeState,
    onSetApiKey: () -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleCheck: () -> Unit,
    onOpenTelegram: () -> Unit,
    onOpenLoginCookie: () -> Unit,
    onOpenProxySettings: () -> Unit,
    onToggleProxy: () -> Unit,
    onSelectSheetMode: (Int) -> Unit,
    onOpenNamesManager: () -> Unit,
    onOpenMailMod: () -> Unit,
    onOpenOtpHistory: () -> Unit,
    onClearSheet: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenUserAgent: () -> Unit,
    onRotateDeviceId: () -> Unit = {},
    onUploadPpFolder: () -> Unit = {},
    onToggleCustomPpMode: (Boolean) -> Unit = {},
    onSelectAutoCreateGender: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenCountrySelector: () -> Unit = {},
    onOpenCountryNameSelector: () -> Unit = onOpenCountrySelector,
    onOpenCountryPhotoSelector: () -> Unit = {}
) {
    val palette = LocalRcPalette.current
    val selectedLang = FacebookLanguages.findByLocale(state.fbLocale)
    val speedLabel = if (state.speedMultiplier % 1f == 0f) {
        "${state.speedMultiplier.toInt()}x"
    } else {
        "${state.speedMultiplier}x"
    }

    ModalDrawerSheet(
        drawerContainerColor = palette.drawerBackground,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Header Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (palette.isDark) {
                                listOf(Color(0xFF0F2038), Color(0xFF132C4A), Color(0xFF1B1938))
                            } else {
                                listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF2563EB))
                            }
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = BrandCyan.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Z.HUB_TITLE,
                                color = BrandAmber,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Control Center",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (state.isAppEnabled) Color(0xFF34D399) else Color(0xFFF87171))
                                )
                                Text(
                                    text = if (state.rcApiKey.isNotBlank()) "READY" else "NO KEY",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Live Proxy IP & Country Strip inside Menu Thumbnail Header
                    val hasProxy = proxyState.isConnected
                    val headerCountry = proxyState.exitCountryName.ifBlank { proxyState.exitCountry }
                    val headerFlag = proxyState.exitFlag.ifBlank { if (hasProxy) "🛡️" else "🌐" }
                    Surface(
                        color = if (hasProxy) Color(0xFF064E3B).copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasProxy) Color(0xFF34D399).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenProxySettings)
                            .testTag("menu_header_proxy_ip_badge")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasProxy) Color(0xFF34D399) else Color(0xFF94A3B8))
                            )
                            Text(
                                text = headerFlag,
                                fontSize = 13.sp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        hasProxy && proxyState.exitIp.isNotEmpty() ->
                                            "IP: ${proxyState.exitIp}"
                                        hasProxy && proxyState.isAutoResolving ->
                                            proxyState.targetCountryLabel.ifBlank { "Resolving IP..." }
                                        hasProxy ->
                                            "Proxy: ${proxyState.activeProfile.host}"
                                        proxyState.isAutoResolving ->
                                            "Connecting ${proxyState.targetCountryLabel}..."
                                        else -> "IP: Direct (Proxy OFF)"
                                    },
                                    color = if (hasProxy) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.9f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (hasProxy) {
                                    val subParts = buildList {
                                        if (headerCountry.isNotEmpty()) add(headerCountry)
                                        add(proxyState.activeProfile.protocol.label)
                                        if (proxyState.latencyMs > 0L) add("${proxyState.latencyMs}ms")
                                    }
                                    Text(
                                        text = subParts.joinToString(" • "),
                                        color = Color(0xFF67E8F9),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (proxyState.autoCountryProxyEnabled) {
                                Surface(
                                    color = Color(0xFF0EA5E9).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(0.8.dp, Color(0xFF38BDF8).copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "AUTO",
                                        color = Color(0xFF7DD3FC),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(
                            text = "ID: ${state.currentDeviceId.take(6).ifEmpty { "AUTO" }}",
                            accent = Color(0xFF67E8F9)
                        )
                        StatusChip(
                            text = "Sheet #${state.sheetModeType}",
                            accent = Color(0xFF6EE7B7)
                        )
                        StatusChip(
                            text = selectedLang.locale.uppercase(),
                            accent = Color(0xFFFDE68A)
                        )
                        StatusChip(
                            text = if (state.autoCreateGender == "female") "FEMALE" else "MALE",
                            accent = if (state.autoCreateGender == "female") Color(0xFFF9A8D4) else Color(0xFF93C5FD)
                        )
                    }
                }
            }

            // QUICK CONTROLS (2x2 Bento Grid)
            SectionLabel(title = "QUICK CONTROLS", color = SectionCyan)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BentoControlTile(
                        title = "Check 2x",
                        statusText = if (state.isCheckEnabled) "ON" else "OFF",
                        icon = Icons.Filled.Shield,
                        accentColor = DrawerCheckGreen,
                        isActive = state.isCheckEnabled,
                        testTag = "menu_check_toggle",
                        onClick = onToggleCheck,
                        modifier = Modifier.weight(1f)
                    )
                    BentoControlTile(
                        title = "Login CC",
                        statusText = "COOKIE",
                        icon = Icons.Filled.VpnKey,
                        accentColor = Color(0xFF7C3AED),
                        isActive = true,
                        testTag = "menu_login_cc",
                        onClick = onOpenLoginCookie,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BentoControlTile(
                        title = "Speed",
                        statusText = speedLabel,
                        icon = Icons.Filled.Speed,
                        accentColor = DrawerSpeedBrown,
                        isActive = true,
                        testTag = "menu_speed_settings",
                        onClick = onOpenSpeed,
                        modifier = Modifier.weight(1f)
                    )
                    BentoControlTile(
                        title = "User-Agent",
                        statusText = if (state.currentUserAgent.isNotEmpty()) "Custom" else "Auto",
                        icon = Icons.Filled.Language,
                        accentColor = Color(0xFF0E7490),
                        isActive = state.currentUserAgent.isNotEmpty(),
                        testTag = "menu_user_agent",
                        onClick = onOpenUserAgent,
                        modifier = Modifier.weight(1f)
                    )
                }

                // IN-APP PROXY QUICK CONTROL CARD (Super Proxy / Tun2Tap style)
                val proxyActive = proxyState.isConnected
                val proxyAccent = if (proxyActive) Color(0xFF10B981) else Color(0xFF38BDF8)
                Surface(
                    color = if (proxyActive) {
                        Color(0xFF10B981).copy(alpha = if (palette.isDark) 0.18f else 0.12f)
                    } else {
                        palette.inputBackground
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (proxyActive) 1.4.dp else 1.dp,
                        if (proxyActive) Color(0xFF10B981) else palette.inputBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenProxySettings)
                        .testTag("menu_proxy_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    proxyAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                                )
                                .border(1.dp, proxyAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VpnLock,
                                contentDescription = "In-App Proxy",
                                tint = proxyAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "App Proxy",
                                    color = palette.primaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (proxyActive) Color(0xFF10B981) else palette.drawerInactiveItem,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (proxyActive) proxyState.activeProfile.protocol.label else "OFF",
                                        color = if (proxyActive) Color.White else palette.secondaryText,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    proxyActive && proxyState.exitIp.isNotEmpty() -> {
                                        val ccTag = proxyState.exitCountryName.ifBlank { proxyState.exitCountry }
                                        val ccPart = if (ccTag.isNotEmpty()) " (${proxyState.exitFlag}$ccTag)" else ""
                                        "${proxyState.exitIp}$ccPart"
                                    }
                                    proxyActive ->
                                        "${proxyState.activeProfile.host}:${proxyState.activeProfile.port} (Active)"
                                    proxyState.autoCountryProxyEnabled ->
                                        "Auto-Country: Fresh→ON • UID→OFF"
                                    proxyState.activeProfile.isValid ->
                                        "${proxyState.activeProfile.protocol.label} • ${proxyState.activeProfile.host}:${proxyState.activeProfile.port}"
                                    else -> "SOCKS5 / HTTP / HTTPS (In-App)"
                                },
                                color = if (proxyActive) Color(0xFF34D399) else palette.secondaryText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = proxyState.isConnected || proxyState.isEnabled,
                            onCheckedChange = { onToggleProxy() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF10B981),
                                uncheckedThumbColor = Color(0xFF94A3B8),
                                uncheckedTrackColor = Color(0xFF1E293B)
                            ),
                            modifier = Modifier.testTag("menu_proxy_switch")
                        )
                    }
                }
            }

            // AUTO CREATE GENDER (Male / Female)
            SectionLabel(title = "AUTO CREATE GENDER", color = SectionCyan)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GenderSelectorTile(
                    label = "Male",
                    icon = Icons.Filled.Male,
                    accentColor = Color(0xFF2563EB),
                    isSelected = state.autoCreateGender != "female",
                    testTag = "menu_gender_male",
                    onClick = { onSelectAutoCreateGender("male") },
                    modifier = Modifier.weight(1f)
                )
                GenderSelectorTile(
                    label = "Female",
                    icon = Icons.Filled.Female,
                    accentColor = Color(0xFFDB2777),
                    isSelected = state.autoCreateGender == "female",
                    testTag = "menu_gender_female",
                    onClick = { onSelectAutoCreateGender("female") },
                    modifier = Modifier.weight(1f)
                )
            }

            // SYSTEM & IDENTITY GROUP CARD
            SectionLabel(title = "SYSTEM & IDENTITY", color = SectionCyan)

            Surface(
                color = palette.inputBackground,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.inputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    DrawerMenuRow(
                        title = "Proxy Tunnel",
                        subtitle = if (proxyState.isConnected) {
                            "Running: ${proxyState.activeProfile.protocol.label} • ${proxyState.activeProfile.displayAddress()}"
                        } else {
                            "Configure SOCKS5, HTTP, HTTPS inside app"
                        },
                        icon = Icons.Filled.VpnLock,
                        badgeColor = if (proxyState.isConnected) Color(0xFF10B981) else Color(0xFF0EA5E9),
                        trailingChip = if (proxyState.isConnected) "ON" else "SETUP",
                        testTag = "menu_proxy_settings",
                        onClick = onOpenProxySettings
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "RC API Key",
                        subtitle = if (state.rcApiKey.isNotBlank()) "Key: ••••${state.rcApiKey.takeLast(4)}" else "Tap to set API key",
                        icon = Icons.Filled.Key,
                        badgeColor = DrawerApiBlue,
                        trailingChip = if (state.rcApiKey.isNotBlank()) "SET" else "ADD",
                        testTag = "menu_set_rc_api_key",
                        onClick = onSetApiKey
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "Device Identity",
                        subtitle = "${state.currentDeviceLabel.ifEmpty { "Auto" }} (${state.currentDeviceId.take(6)})",
                        icon = Icons.Filled.PermDeviceInformation,
                        badgeColor = Color(0xFF059669),
                        trailingIcon = Icons.Filled.Refresh,
                        trailingChip = "NEW",
                        testTag = "menu_device_id",
                        onClick = onRotateDeviceId
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = Z.TG_HANDLE,
                        subtitle = "Official Telegram channel",
                        icon = Icons.AutoMirrored.Filled.Send,
                        badgeColor = DrawerTelegramBlue,
                        trailingChip = "JOIN",
                        testTag = "menu_telegram_channel",
                        onClick = onOpenTelegram
                    )
                }
            }

            // SHEET FORMAT (Serial Vertical List)
            SectionLabel(title = "SHEET FORMAT", color = SectionCyan)

            val formats = listOf(
                1 to "1. uid + pass + cookie",
                2 to "2. uid + pass + 2fa",
                3 to "3. uid + pass + cookie + mail",
                4 to "4. uid + pass + cookie + 2fa",
                5 to "5. uid + pass + 2fa + cookie",
                6 to "6. uid + pass + 2fa + mail"
            )

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                formats.forEach { (mode, title) ->
                    SheetFormatSerialRow(
                        title = title,
                        isSelected = state.sheetModeType == mode,
                        testTag = "menu_mode_$mode",
                        onClick = { onSelectSheetMode(mode) }
                    )
                }
            }

            // AUTOMATION & DATA GROUP CARD
            SectionLabel(title = "TOOLS & DATA", color = BrandAmber)

            Surface(
                color = palette.inputBackground,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.inputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    DrawerMenuRow(
                        title = "Select Country (Name)",
                        subtitle = "${state.selectedNameCountryName} (${state.selectedNameCountryIso}) • 50,000+ Native Names",
                        icon = Icons.Filled.Public,
                        badgeColor = SectionGreen,
                        trailingChip = state.selectedNameCountryIso,
                        testTag = "menu_country_name_selector",
                        onClick = onOpenCountryNameSelector
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "Select Country (PP / Photo)",
                        subtitle = "${state.selectedPhotoCountryName} (${state.selectedPhotoCountryIso}) • 10K Boys & 10K Girls",
                        icon = Icons.Filled.PhotoLibrary,
                        badgeColor = Color(0xFFF472B6),
                        trailingChip = state.selectedPhotoCountryIso,
                        testTag = "menu_country_photo_selector",
                        onClick = onOpenCountryPhotoSelector
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "Names Manager",
                        subtitle = "Custom & random profiles",
                        icon = Icons.Filled.Edit,
                        badgeColor = DrawerNamesOrange,
                        testTag = "menu_custom_name",
                        onClick = onOpenNamesManager
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "Mail Mod (DongVan)",
                        subtitle = "Mail list & API config",
                        icon = Icons.Filled.Email,
                        badgeColor = DrawerMailBlue,
                        testTag = "menu_mail_mod",
                        onClick = onOpenMailMod
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "OTP History",
                        subtitle = "Recent verification logs",
                        icon = Icons.Filled.History,
                        badgeColor = DrawerHistoryPurple,
                        testTag = "menu_history_otp",
                        onClick = onOpenOtpHistory
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    DrawerMenuRow(
                        title = "Theme Mode",
                        subtitle = if (state.isDarkTheme) "Dark Mode (Moon)" else "Light Mode (Sun)",
                        icon = if (state.isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        badgeColor = BrandAmber,
                        trailingChip = if (state.isDarkTheme) "DARK" else "LIGHT",
                        testTag = "menu_theme_toggle",
                        onClick = onToggleTheme
                    )
                }
            }

            // AUTO PP & CUSTOM PHOTOS CARD
            SectionLabel(title = "AUTO PP & CUSTOM FOLDER", color = BrandAmber)

            Surface(
                color = palette.inputBackground,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.inputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    DrawerMenuRow(
                        title = "Upload PP",
                        subtitle = if (state.customPpFolderName.isNotEmpty()) {
                            "${state.customPpFolderName} (${state.customPpCount} pics)"
                        } else {
                            "Choose photo folder from File Manager"
                        },
                        icon = Icons.Filled.FolderOpen,
                        badgeColor = Color(0xFFEA580C),
                        trailingChip = if (state.customPpCount > 0) "${state.customPpCount} PICS" else "FOLDER",
                        testTag = "menu_upload_pp",
                        onClick = onUploadPpFolder
                    )
                    HorizontalDivider(color = palette.inputBorder.copy(alpha = 0.65f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onToggleCustomPpMode(!state.isCustomPpMode) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("menu_custom_pp_switch_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0284C7).copy(alpha = if (palette.isDark) 0.22f else 0.14f))
                                .border(1.dp, Color(0xFF0284C7).copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Custom vs Auto PP Switch",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isCustomPpMode) "PP Source: Custom" else "PP Source: Auto",
                                color = palette.primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.isCustomPpMode) {
                                    "Rotating photos from your folder"
                                } else {
                                    "Using 40,000 unique AI designs"
                                },
                                color = palette.secondaryText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = state.isCustomPpMode,
                            onCheckedChange = onToggleCustomPpMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFEA580C),
                                uncheckedThumbColor = Color(0xFF94A3B8),
                                uncheckedTrackColor = Color(0xFF1E293B)
                            ),
                            modifier = Modifier.testTag("menu_custom_pp_switch")
                        )
                    }
                }
            }

            // DESTRUCTIVE ACTION CARD
            Surface(
                color = Color(0xFF991B1B).copy(alpha = if (palette.isDark) 0.28f else 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClearSheet)
                    .testTag("menu_sheet_clear")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFFDC2626)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear Excel Sheet",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clear Excel Sheet",
                            color = if (palette.isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Delete saved sheet rows",
                            color = palette.secondaryText,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SectionLabel(title: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = title,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp
        )
    }
}

@Composable
private fun StatusChip(text: String, accent: Color) {
    Surface(
        color = Color.Black.copy(alpha = 0.28f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun BentoControlTile(
    title: String,
    statusText: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRcPalette.current
    val containerBg = if (isActive) {
        accentColor.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
    } else {
        palette.inputBackground
    }
    val borderColor = if (isActive) {
        accentColor.copy(alpha = 0.7f)
    } else {
        palette.inputBorder
    }

    Surface(
        color = containerBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isActive) accentColor else palette.drawerInactiveItem),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isActive) Color.White else palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Surface(
                    color = if (isActive) accentColor else palette.drawerInactiveItem,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = statusText,
                        color = if (isActive) Color.White else palette.secondaryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawerMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    trailingChip: String? = null,
    trailingIcon: ImageVector? = null,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalRcPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f))
                .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (palette.isDark) badgeColor.copy(alpha = 1f) else badgeColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = palette.secondaryText,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (trailingChip != null) {
            Surface(
                color = badgeColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (trailingIcon != null) {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = trailingChip,
                        color = if (palette.isDark) Color.White else badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SheetFormatSerialRow(
    title: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalRcPalette.current
    val bgColor = if (isSelected) {
        DrawerFormatActiveGreen.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
    } else {
        palette.inputBackground
    }
    val borderColor = if (isSelected) DrawerFormatActiveGreen else palette.inputBorder

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = if (isSelected) {
                    if (palette.isDark) Color.White else Color(0xFF065F46)
                } else {
                    palette.primaryText
                },
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = DrawerFormatActiveGreen,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun GenderSelectorTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRcPalette.current
    val bgColor = if (isSelected) {
        accentColor.copy(alpha = if (palette.isDark) 0.28f else 0.14f)
    } else {
        palette.inputBackground
    }
    val borderColor = if (isSelected) accentColor else palette.inputBorder

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) accentColor else palette.drawerInactiveItem),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isSelected) Color.White else palette.secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (isSelected && palette.isDark) Color.White else palette.primaryText,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "$label selected",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
