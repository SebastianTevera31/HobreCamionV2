package com.rfz.appflotal.presentation.ui.monitor.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.rfz.appflotal.R
import com.rfz.appflotal.presentation.theme.HombreCamionTheme
import com.rfz.appflotal.presentation.theme.primaryLight
import com.rfz.appflotal.presentation.theme.secondaryLight
import com.rfz.appflotal.presentation.ui.languaje.LocalizedApp
import com.rfz.appflotal.presentation.ui.monitor.viewmodel.ConfigurationItem

/** Aviso dentro del diálogo sobre qué pasará con las llantas al confirmar. */
@Composable
internal fun ConfigurationNote(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor
        )
    }
}

@Composable
fun DropDownConfigurationMenu(
    @StringRes title: Int,
    values: List<ConfigurationItem>,
    modifier: Modifier = Modifier,
    defaultOption: ConfigurationItem? = null,
    // Sin conexión solo se muestra el valor: el candado indica que no se puede cambiar.
    habilitado: Boolean = true,
    selectedOption: (ConfigurationItem) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var parentSize by remember { mutableStateOf(Size.Zero) }
    var selectedItem by remember(defaultOption) { mutableStateOf(defaultOption) }

    val displayedText = selectedItem?.let { etiquetaConfiguracion(it) }.orEmpty()
    val colorBorde = if (habilitado) primaryLight else MaterialTheme.colorScheme.outlineVariant
    val colorTexto = if (habilitado) secondaryLight else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .border(width = 1.dp, color = colorBorde, RoundedCornerShape(12.dp))
            .clickable(enabled = habilitado) { expanded = true }
            .onGloballyPositioned { coordinates ->
                parentSize = coordinates.size.toSize()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape = RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayedText.ifEmpty { stringResource(title) },
                color = colorTexto,
                modifier = Modifier.weight(1f)
            )
            if (habilitado) {
                Icon(
                    painter = painterResource(R.drawable.drop_down_arrow),
                    contentDescription = null,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colorTexto,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded && habilitado,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .width(with(LocalDensity.current) { parentSize.width.toDp() })
        ) {
            values.forEach { item ->
                LocalizedApp {
                    DropdownMenuItem(
                        text = { Text(text = etiquetaConfiguracion(item)) },
                        onClick = {
                            selectedItem = item
                            selectedOption(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun etiquetaConfiguracion(item: ConfigurationItem): String =
    if (item.tireCount.isNotEmpty()) stringResource(R.string.llantas_number, item.tireCount)
    else item.rawDescription

@Preview(showBackground = true)
@Composable
private fun DropDownConfigurationMenuPreview() {
    HombreCamionTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DropDownConfigurationMenu(
                title = R.string.configuracion_monitor,
                values = emptyList(),
                defaultOption = ConfigurationItem(1, "TALON 10", "10"),
                selectedOption = {}
            )
            DropDownConfigurationMenu(
                title = R.string.configuracion_monitor,
                values = emptyList(),
                defaultOption = ConfigurationItem.desdeBaseLocal("BASE 10"),
                habilitado = false,
                selectedOption = {}
            )
            ConfigurationNote(
                text = "Se montarán 10 llantas automáticamente.",
                icon = Icons.Outlined.Info,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
