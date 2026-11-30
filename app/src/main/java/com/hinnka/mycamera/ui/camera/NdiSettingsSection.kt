package com.hinnka.mycamera.ui.camera

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hinnka.mycamera.ndi.NdiSender
import com.hinnka.mycamera.ui.theme.AccentColor
import com.hinnka.mycamera.ui.theme.TextSecondary

/**
 * Ajustes de la transmisión NDI: nombre de la fuente y calidad del cuadro.
 * Se muestran dentro del panel de ajustes de la cámara.
 */
@Composable
fun NdiSettingsSection(
    sourceName: String,
    onSourceNameChange: (String) -> Unit,
    quality: Int,
    onQualityChange: (Int) -> Unit,
    live: Boolean,
    modifier: Modifier = Modifier
) {
    var draftName by remember(sourceName) { mutableStateOf(sourceName) }
    val cleanedDraft = NdiSender.cleanSourceName(draftName)
    val applyName = {
        draftName = cleanedDraft
        if (cleanedDraft != sourceName) onSourceNameChange(cleanedDraft)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "NDI",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (live) "En vivo" else "Apagado",
                color = if (live) Color(0xFF63F5A2) else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draftName,
                onValueChange = { if (it.length <= 63) draftName = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text("Nombre de la fuente", fontSize = 11.sp) },
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = { applyName() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = AccentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedLabelColor = AccentColor,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = AccentColor
                )
            )
            if (draftName != sourceName) {
                TextButton(onClick = { applyName() }) {
                    Text(
                        text = "Aplicar",
                        color = AccentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NdiSender.qualityOptions.forEachIndexed { index, label ->
                val selected = index == quality
                FilterChip(
                    selected = selected,
                    onClick = { onQualityChange(index) },
                    label = {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        labelColor = Color.White.copy(alpha = 0.85f),
                        selectedContainerColor = AccentColor.copy(alpha = 0.22f),
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = Color.White.copy(alpha = 0.20f),
                        selectedBorderColor = AccentColor.copy(alpha = 0.85f)
                    ),
                    shape = RoundedCornerShape(50)
                )
            }
        }
        Text(
            text = "Calidad de la transmisión NDI",
            color = TextSecondary,
            fontSize = 10.sp,
            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
        )
    }
}
