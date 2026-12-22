package com.aila.quicktrack.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aila.quicktrack.R
import com.aila.quicktrack.data.AnimationSpeedConfig
import com.aila.quicktrack.data.AppColorScheme
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.AppThemeMode
import com.aila.quicktrack.data.BarDensity
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TimeFormatMode
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.theme.LocalIsDarkTheme
import com.aila.quicktrack.ui.theme.resolveAppColorScheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    colorSchemePreset: AppColorScheme,
    language: AppLanguage,
    animationSpeed: Float,
    minTimeUnit: MinTimeUnit,
    timeFormatMode: TimeFormatMode,
    barDensity: BarDensity,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onColorSchemeChange: (AppColorScheme) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onAnimationSpeedChange: (Float) -> Unit,
    onMinTimeUnitChange: (MinTimeUnit) -> Unit,
    onTimeFormatModeChange: (TimeFormatMode) -> Unit,
    onBarDensityChange: (BarDensity) -> Unit,
    onBackClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showColorSchemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val themeSubtitle = when (themeMode) {
        AppThemeMode.LIGHT -> strings.themeLight
        AppThemeMode.DARK -> strings.themeDark
        AppThemeMode.SYSTEM -> strings.themeSystem
    }

    val languageSubtitle = when (language) {
        AppLanguage.ZH -> strings.languageChinese
        AppLanguage.EN -> strings.languageEnglish
    }

    val snappedSpeed = AnimationSpeedConfig.snap(animationSpeed)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.menuSetting,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = strings.backDesc
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 20.dp,
                        bottom = innerPadding.calculateBottomPadding() + 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Appearance & General Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingOptionRow(
                            iconRes = R.drawable.ic_contrast,
                            title = strings.settingsThemeTitle,
                            subtitle = themeSubtitle,
                            onClick = { showThemeDialog = true }
                        )
                        SettingRowDivider()
                        SettingOptionRow(
                            iconRes = R.drawable.ic_palette,
                            title = strings.settingsColorSchemeTitle,
                            subtitle = strings.colorSchemeName(colorSchemePreset),
                            onClick = { showColorSchemeDialog = true }
                        )
                        SettingRowDivider()
                        SettingOptionRow(
                            iconRes = R.drawable.ic_language,
                            title = strings.settingsLanguageTitle,
                            subtitle = languageSubtitle,
                            onClick = { showLanguageDialog = true }
                        )
                        SettingRowDivider()
                        AnimationSpeedRow(
                            iconRes = R.drawable.ic_speed,
                            title = strings.settingsAnimationSpeedTitle,
                            speed = snappedSpeed,
                            onSpeedChange = { raw ->
                                val next = AnimationSpeedConfig.snap(raw)
                                if (next != snappedSpeed) {
                                    onAnimationSpeedChange(next)
                                }
                            }
                        )
                    }
                }

                // Timeline & Time Display Card (expandable dropdowns on the right)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingDropdownRow(
                            iconRes = R.drawable.ic_calendar,
                            title = strings.settingsMinTimeUnitTitle,
                            selected = minTimeUnit,
                            options = MinTimeUnit.entries,
                            labelFor = strings.minTimeUnitLabel,
                            onSelect = onMinTimeUnitChange
                        )
                        SettingRowDivider()
                        SettingDropdownRow(
                            iconRes = R.drawable.ic_schedule,
                            title = strings.settingsTimeFormatTitle,
                            selected = timeFormatMode,
                            options = TimeFormatMode.entries,
                            labelFor = strings.timeFormatLabel,
                            onSelect = onTimeFormatModeChange
                        )
                        SettingRowDivider()
                        SettingDropdownRow(
                            iconRes = R.drawable.ic_bar_density,
                            title = strings.settingsBarDensityTitle,
                            selected = barDensity,
                            options = BarDensity.entries,
                            labelFor = strings.barDensityLabel,
                            onSelect = onBarDensityChange
                        )
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = strings.settingsThemeTitle,
            options = listOf(
                AppThemeMode.LIGHT to strings.themeLight,
                AppThemeMode.DARK to strings.themeDark,
                AppThemeMode.SYSTEM to strings.themeSystem
            ),
            selected = themeMode,
            cancelLabel = strings.actionCancel,
            onSelect = { mode ->
                onThemeModeChange(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showColorSchemeDialog) {
        ColorSchemePickerDialog(
            selected = colorSchemePreset,
            onSelect = { scheme ->
                onColorSchemeChange(scheme)
                showColorSchemeDialog = false
            },
            onDismiss = { showColorSchemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        SingleChoiceDialog(
            title = strings.settingsLanguageTitle,
            options = listOf(
                AppLanguage.ZH to strings.languageChinese,
                AppLanguage.EN to strings.languageEnglish
            ),
            selected = language,
            cancelLabel = strings.actionCancel,
            onSelect = { lang ->
                onLanguageChange(lang)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun SettingRowDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    )
}

@Composable
private fun SettingOptionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun <T> SettingDropdownRow(
    @DrawableRes iconRes: Int,
    title: String,
    selected: T,
    options: List<T>,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .clickable { expanded = true }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(12.dp))

        Box {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labelFor(selected),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_drop_down),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = colorScheme.surfaceContainerHigh
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = labelFor(option),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = colorScheme.primary
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimationSpeedRow(
    @DrawableRes iconRes: Int,
    title: String,
    speed: Float,
    onSpeedChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.width(88.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = AnimationSpeedConfig.formatLabel(speed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Slider(
            value = speed,
            onValueChange = onSpeedChange,
            valueRange = AnimationSpeedConfig.MIN_SPEED..AnimationSpeedConfig.MAX_SPEED,
            steps = AnimationSpeedConfig.SLIDER_STEPS,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ColorSchemePickerDialog(
    selected: AppColorScheme,
    onSelect: (AppColorScheme) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    val context = LocalContext.current

    val rows = remember { AppColorScheme.entries.chunked(4) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = strings.dialogChooseColorSchemeTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowItems.forEach { preset ->
                                val preview = remember(preset, darkTheme) {
                                    resolveAppColorScheme(preset, darkTheme, context)
                                }
                                MonetSwatchItem(
                                    label = strings.colorSchemeName(preset),
                                    topColor = preview.primaryContainer,
                                    bottomLeftColor = preview.primary,
                                    bottomRightColor = preview.secondary,
                                    isSelected = preset == selected,
                                    ringColor = colorScheme.primary,
                                    onClick = { onSelect(preset) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = strings.actionCancel)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonetSwatchItem(
    label: String,
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    isSelected: Boolean,
    ringColor: Color,
    onClick: () -> Unit
) {
    val checkTint = if (topColor.luminance() > 0.5f) Color(0xFF1D1B20) else Color.White

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .then(
                    if (isSelected) {
                        Modifier.border(width = 2.5.dp, color = ringColor, shape = CircleShape)
                    } else {
                        Modifier
                    }
                )
                .padding(if (isSelected) 3.5.dp else 0.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = topColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true
                )
                drawArc(
                    color = bottomLeftColor,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true
                )
                drawArc(
                    color = bottomRightColor,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true
                )
            }
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = checkTint
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    cancelLabel: String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(value) }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(text = cancelLabel)
                    }
                }
            }
        }
    }
}
