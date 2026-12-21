package com.aila.quicktrack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aila.quicktrack.R
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.theme.LocalIsDarkTheme

@Composable
fun TrackEditorDialog(
    initialName: String = "",
    initialColorKey: String = TrackColorPreset.MONET.key,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorKey: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedColorKey by remember(initialColorKey) { mutableStateOf(initialColorKey) }
    val colorScheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    val strings = LocalAppStrings.current
    val trimmedName = name.trim()

    val colorListState = rememberLazyListState()
    LaunchedEffect(initialColorKey) {
        val index = TrackColorPreset.entries.indexOfFirst { it.key == initialColorKey }
        if (index > 0) {
            colorListState.scrollToItem(index)
        }
    }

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
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = if (isEditing) {
                        strings.dialogEditTrackTitle
                    } else {
                        strings.dialogNameTrackTitle
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = strings.dialogTrackNamePlaceholder,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (trimmedName.isNotEmpty()) {
                                onConfirm(trimmedName, selectedColorKey)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                LazyRow(
                    state = colorListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = TrackColorPreset.entries,
                        key = { it.key }
                    ) { preset ->
                        val palette = preset.resolvePalette(colorScheme, darkTheme)
                        val isSelected = selectedColorKey == preset.key
                        ColorDot(
                            color = palette.swatch,
                            isSelected = isSelected,
                            ringColor = colorScheme.onSurface,
                            onClick = { selectedColorKey = preset.key }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = strings.actionCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (trimmedName.isNotEmpty()) {
                                onConfirm(trimmedName, selectedColorKey)
                            }
                        },
                        enabled = trimmedName.isNotEmpty()
                    ) {
                        Text(
                            text = strings.actionDone,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(
    color: Color,
    isSelected: Boolean,
    ringColor: Color,
    onClick: () -> Unit
) {
    val checkTint = if (color.luminance() > 0.45f) Color(0xFF1D1B20) else Color.White
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .then(
                if (isSelected) {
                    Modifier.border(width = 2.dp, color = ringColor, shape = CircleShape)
                } else {
                    Modifier
                }
            )
            .padding(if (isSelected) 3.dp else 0.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = checkTint
            )
        }
    }
}
