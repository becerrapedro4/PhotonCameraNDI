package com.hinnka.mycamera.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hinnka.mycamera.ui.icons.AppIcons

private val NdiBlue = Color(0xFF3E9BFF)
private val NdiBlueBright = Color(0xFF8CCBFF)
private val NdiLiveGreen = Color(0xFF63F5A2)

/** Pastilla glass azul de la emisión NDI, arriba del obturador en la sección Pro. */
@Composable
fun NdiProPill(
    enabled: Boolean,
    onToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    if (enabled) {
                        listOf(NdiBlueBright.copy(alpha = 0.55f), NdiBlue.copy(alpha = 0.90f))
                    } else {
                        listOf(NdiBlue.copy(alpha = 0.45f), NdiBlue.copy(alpha = 0.22f))
                    }
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (enabled) NdiLiveGreen else Color.White.copy(alpha = 0.55f))
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = if (enabled) "NDI · EN VIVO" else "NDI · EMITIR",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        Spacer(Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onSettingsClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Tune,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
