package com.hinnka.mycamera.ui.camera

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hinnka.mycamera.R
import com.hinnka.mycamera.ndi.NdiSender
import com.hinnka.mycamera.ui.theme.AccentColor
import com.hinnka.mycamera.ui.theme.TextSecondary
import com.hinnka.mycamera.video.VIDEO_AUDIO_INPUT_AUTO
import com.hinnka.mycamera.video.VideoAudioInputOption

/**
 * Ajustes de la transmisión NDI: nombre de la fuente, calidad del cuadro y audio.
 * Se muestran dentro del panel de ajustes de la cámara.
 */
@Composable
fun NdiSettingsSection(
    sourceName: String,
    onSourceNameChange: (String) -> Unit,
    quality: Int,
    onQualityChange: (Int) -> Unit,
    audioEnabled: Boolean,
    onAudioEnabledChange: (Boolean) -> Unit,
    audioInputId: String,
    onAudioInputChange: (String) -> Unit,
    audioInputOptions: List<VideoAudioInputOption>,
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

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Audio",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (audioEnabled) "Activado" else "Desactivado",
                color = if (audioEnabled) Color(0xFF63F5A2) else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Switch(
                checked = audioEnabled,
                onCheckedChange = onAudioEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AccentColor,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.75f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.22f)
                )
            )
        }
        if (audioEnabled) {
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NdiAudioInputChip(
                    label = stringResource(R.string.video_microphone_auto),
                    selected = audioInputId == VIDEO_AUDIO_INPUT_AUTO
                ) { onAudioInputChange(VIDEO_AUDIO_INPUT_AUTO) }
                audioInputOptions.forEach { option ->
                    NdiAudioInputChip(
                        label = videoAudioInputLabel(option),
                        selected = audioInputId == option.id
                    ) { onAudioInputChange(option.id) }
                }
            }
            Text(
                text = "El audio de la entrada elegida se envía junto al vídeo. " +
                    "Si el receptor no recibe sonido, revisa que el permiso de " +
                    "micrófono esté concedido.",
                color = TextSecondary,
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun NdiAudioInputChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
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
