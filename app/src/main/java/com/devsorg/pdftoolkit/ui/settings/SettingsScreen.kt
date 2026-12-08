package com.devsorg.pdftoolkit.ui.settings

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.devsorg.pdftoolkit.ui.components.ExpressiveActionRow
import com.devsorg.pdftoolkit.ui.components.ExpressiveGroupedContainer
import com.devsorg.pdftoolkit.ui.components.ExpressiveSectionHeader
import com.devsorg.pdftoolkit.ui.components.ExpressiveSelectableRow
import com.devsorg.pdftoolkit.ui.components.ExpressiveSwitchRow
import com.devsorg.pdftoolkit.ui.components.expressiveItemShape
import com.devsorg.pdftoolkit.ui.theme.AppThemeMode
import com.devsorg.pdftoolkit.ui.theme.AppThemePalette
import com.devsorg.pdftoolkit.ui.theme.ThemeSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeSettings: ThemeSettings,
    connectedFoldersCount: Int,
    onUpdateThemeSettings: (ThemeSettings) -> Unit,
    onConnectFolderClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Color Palette (3-sector circular swatch tiles) + Dynamic Color
            Column {
                ExpressiveSectionHeader("Color palette")
                ExpressiveGroupedContainer {
                    val hasDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val totalRows = if (hasDynamic) 2 else 1

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(expressiveItemShape(0, totalRows))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppThemePalette.entries.forEach { palette ->
                                val isSelected =
                                    !themeSettings.dynamicColor && themeSettings.themePalette == palette
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .clickable {
                                                onUpdateThemeSettings(
                                                    themeSettings.copy(
                                                        themePalette = palette,
                                                        dynamicColor = false
                                                    )
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                // Top semicircle
                                                drawArc(
                                                    color = palette.primaryPreview,
                                                    startAngle = 180f,
                                                    sweepAngle = 180f,
                                                    useCenter = true
                                                )
                                                // Bottom-left quarter
                                                drawArc(
                                                    color = palette.secondaryPreview,
                                                    startAngle = 90f,
                                                    sweepAngle = 90f,
                                                    useCenter = true
                                                )
                                                // Bottom-right quarter
                                                drawArc(
                                                    color = palette.tertiaryPreview,
                                                    startAngle = 0f,
                                                    sweepAngle = 90f,
                                                    useCenter = true
                                                )
                                            }
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.primaryPreview),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Subtle indicator dots below the palette carousel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppThemePalette.entries.forEach { palette ->
                                val isSelected =
                                    !themeSettings.dynamicColor && themeSettings.themePalette == palette
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 7.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                )
                            }
                        }
                    }

                    if (hasDynamic) {
                        ExpressiveSwitchRow(
                            title = "Dynamic color",
                            subtitle = "Apply colors from wallpapers to the app theme",
                            checked = themeSettings.dynamicColor,
                            shape = expressiveItemShape(1, totalRows),
                            onCheckedChange = { enabled ->
                                onUpdateThemeSettings(themeSettings.copy(dynamicColor = enabled))
                            }
                        )
                    }
                }
            }

            // 2. Theme Mode
            Column {
                ExpressiveSectionHeader("Theme mode")
                ExpressiveGroupedContainer {
                    val modes = AppThemeMode.entries
                    modes.forEachIndexed { index, mode ->
                        ExpressiveSelectableRow(
                            title = mode.label,
                            selected = themeSettings.themeMode == mode,
                            shape = expressiveItemShape(index, modes.size),
                            onClick = {
                                onUpdateThemeSettings(themeSettings.copy(themeMode = mode))
                            }
                        )
                    }
                }
            }

            // 3. Library & Storage
            Column {
                ExpressiveSectionHeader("Library & folders")
                ExpressiveGroupedContainer {
                    ExpressiveActionRow(
                        title = "Connect device folder",
                        subtitle = "$connectedFoldersCount folder(s) connected for auto-sorting",
                        icon = Icons.Rounded.CreateNewFolder,
                        shape = expressiveItemShape(0, 2),
                        onClick = onConnectFolderClick
                    )
                    ExpressiveActionRow(
                        title = "Offline privacy",
                        subtitle = "All scanning, OCR & PDF tools run 100% on-device",
                        icon = Icons.Rounded.Security,
                        shape = expressiveItemShape(1, 2),
                        onClick = {}
                    )
                }
            }

            // 4. Developer & Repository
            Column {
                ExpressiveSectionHeader("Developer & project")
                ExpressiveGroupedContainer {
                    ExpressiveActionRow(
                        title = "PDF-616 on GitHub",
                        subtitle = "github.com/Binondi/PDF-616",
                        icon = Icons.Rounded.Code,
                        shape = expressiveItemShape(0, 5),
                        onClick = { openUrl("https://github.com/Binondi/PDF-616") }
                    )
                    ExpressiveActionRow(
                        title = "Support & issues",
                        subtitle = "Report bugs or request features on GitHub",
                        icon = Icons.Rounded.BugReport,
                        shape = expressiveItemShape(1, 5),
                        onClick = { openUrl("https://github.com/Binondi/PDF-616/issues") }
                    )
                    ExpressiveActionRow(
                        title = "Developer GitHub",
                        subtitle = "@Binondi",
                        icon = Icons.Rounded.Person,
                        shape = expressiveItemShape(2, 5),
                        onClick = { openUrl("https://github.com/Binondi") }
                    )
                    ExpressiveActionRow(
                        title = "Developer Instagram",
                        subtitle = "@_b_borthakur",
                        icon = Icons.Rounded.CameraAlt,
                        shape = expressiveItemShape(3, 5),
                        onClick = { openUrl("https://instagram.com/_b_borthakur") }
                    )
                    ExpressiveActionRow(
                        title = "PDF-616",
                        subtitle = "Version 1.0 • Material 3 Expressive",
                        icon = Icons.Rounded.Info,
                        shape = expressiveItemShape(4, 5),
                        onClick = {}
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
