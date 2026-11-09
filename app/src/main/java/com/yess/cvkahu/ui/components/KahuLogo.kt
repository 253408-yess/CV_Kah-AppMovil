package com.yess.cvkahu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yess.cvkahu.ui.theme.KahuCrema
import com.yess.cvkahu.ui.theme.KahuOscuro

@Composable
fun KahuLogo(
    modifier: Modifier = Modifier,
    size: Dp = 100.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(KahuOscuro),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Icono representativo de mascota / huella simulada con texto o símbolo
            Text(
                text = "🐾",
                fontSize = (size.value * 0.3f).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "KAHÚ",
                color = KahuCrema,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.18f).sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}
