package com.yess.cvkahu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yess.cvkahu.ui.theme.KahuStatusAttending
import com.yess.cvkahu.ui.theme.KahuStatusCompleted
import com.yess.cvkahu.ui.theme.KahuStatusWaiting

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, label) = when (status.uppercase()) {
        "ESPERANDO", "PENDIENTE" -> Triple(KahuStatusWaiting, Color.White, "Esperando")
        "EN ATENCIÓN", "EN_ATENCION", "EN_PROCESO" -> Triple(KahuStatusAttending, Color.White, "En Atención")
        "COMPLETADA" -> Triple(KahuStatusCompleted, Color.White, "Completada")
        else -> Triple(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary, status)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp
        )
    }
}
