package com.cuevas.lexa.ui.cases.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBorder
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText

@Composable
fun CaseCard(
    case: CaseRecord,
    clientName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp),
        color = LexaSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder.copy(alpha = 0.7f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    case.area.uppercase(),
                    color = LexaAccent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LexaSurfaceSecondary)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                Spacer(Modifier.weight(1f))
                StatusLabel(case.status)
            }
            Spacer(Modifier.height(13.dp))
            Text(
                case.title,
                color = LexaText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                clientName,
                color = LexaMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!case.caseNumber.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text("Exp. ${case.caseNumber}", color = LexaMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun StatusLabel(status: String) {
    val tint = when (status) {
        "Activo" -> Color(0xFF34D399)
        "Concluido" -> Color(0xFF60A5FA)
        "En pausa" -> Color(0xFFF5C76A)
        else -> LexaMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Spacer(
            Modifier
                .width(6.dp)
                .height(6.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Text(status, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
