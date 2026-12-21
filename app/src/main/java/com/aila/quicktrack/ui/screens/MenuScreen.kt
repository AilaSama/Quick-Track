package com.aila.quicktrack.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.aila.quicktrack.R
import com.aila.quicktrack.ui.components.ConfirmActionDialog
import com.aila.quicktrack.ui.i18n.LocalAppStrings

@Composable
fun MenuScreen(
    onCloseClick: () -> Unit,
    onSettingClick: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showExportConfirm by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                IconButton(onClick = onCloseClick) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = strings.closeDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MenuOptionRow(
                        iconRes = R.drawable.ic_settings,
                        label = strings.menuSetting,
                        onClick = onSettingClick
                    )
                    MenuRowDivider()
                    MenuOptionRow(
                        iconRes = R.drawable.ic_export,
                        label = strings.menuExport,
                        onClick = { showExportConfirm = true }
                    )
                    MenuRowDivider()
                    MenuOptionRow(
                        iconRes = R.drawable.ic_import,
                        label = strings.menuImport,
                        onClick = onImportClick
                    )
                    MenuRowDivider()
                    MenuOptionRow(
                        iconRes = R.drawable.ic_info,
                        label = strings.menuAbout,
                        onClick = onAboutClick
                    )
                }
            }
        }
    }

    if (showExportConfirm) {
        ConfirmActionDialog(
            message = strings.exportConfirmMessage,
            onDismiss = { showExportConfirm = false },
            onConfirm = {
                showExportConfirm = false
                onExportClick()
            }
        )
    }
}

@Composable
private fun MenuRowDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.surfaceContainer
    )
}

@Composable
private fun MenuOptionRow(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
