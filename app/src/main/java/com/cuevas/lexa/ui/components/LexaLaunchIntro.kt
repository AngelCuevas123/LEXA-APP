package com.cuevas.lexa.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText

@Composable
fun LexaLaunchIntro() {
    val motion = rememberInfiniteTransition(label = "lexa_intro")
    val pulse = motion.animateFloat(
        initialValue = 0.91f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(1450), RepeatMode.Reverse),
        label = "intro_pulse"
    ).value
    val orbit = motion.animateFloat(
        initialValue = -16f,
        targetValue = 344f,
        animationSpec = infiniteRepeatable(tween(5200)),
        label = "intro_orbit"
    ).value
    val glow = motion.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "intro_glow"
    ).value

    Box(
        modifier = Modifier.fillMaxSize().background(LexaBackground),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(286.dp).scale(pulse)
                .border(1.dp, LexaAccent.copy(alpha = 0.13f), CircleShape)
        )
        Box(
            modifier = Modifier.size(226.dp).rotate(orbit)
                .border(1.dp, LexaAccent.copy(alpha = 0.25f), CircleShape)
        ) {
            Box(
                modifier = Modifier.align(Alignment.TopCenter).size(8.dp)
                    .background(LexaAccent.copy(alpha = glow), CircleShape)
            )
        }
        Box(
            modifier = Modifier.size(166.dp)
                .border(1.dp, LexaSurfaceSecondary.copy(alpha = 0.72f), CircleShape)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier.size(76.dp)
                    .background(LexaAccent, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("L", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
            }
            Spacer(Modifier.height(23.dp))
            Text(
                "LEXA",
                color = LexaText,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 7.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "ESPACIO JURÍDICO",
                color = LexaMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.7.sp
            )
            Spacer(Modifier.height(42.dp))
            Text(
                "Tu trabajo, en orden.",
                color = LexaMuted,
                fontSize = 11.sp,
                letterSpacing = 0.6.sp
            )
        }
    }
}
