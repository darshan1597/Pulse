package com.saush.pulse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saush.pulse.ui.theme.PulseBackground
import com.saush.pulse.ui.theme.PulseBorder
import com.saush.pulse.ui.theme.PulsePeach
import com.saush.pulse.ui.theme.PulsePeachStrong
import com.saush.pulse.ui.theme.PulseSurface
import com.saush.pulse.ui.theme.PulseSurfaceElevated
import com.saush.pulse.ui.theme.PulseText
import com.saush.pulse.ui.theme.PulseTextSecondary

@Composable
fun PulseBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PulseBackground, Color(0xFF181513), PulseBackground),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = PulsePeach.copy(alpha = 0.12f),
                startAngle = 198f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(-size.width * 0.3f, size.height * 0.66f),
                size = Size(size.width * 1.7f, size.height * 0.55f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        content()
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        PulseSurfaceElevated.copy(alpha = 0.94f),
                        PulseSurface.copy(alpha = 0.94f),
                    ),
                ),
                RoundedCornerShape(24.dp),
            )
            .border(1.dp, PulseBorder.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
            .padding(20.dp),
    ) {
        content()
    }
}

@Composable
fun PulseLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(width = 48.dp, height = 34.dp)) {
            val heights = listOf(8f, 18f, 28f, 14f, 32f, 20f, 10f)
            val gap = size.width / (heights.size + 1)
            heights.forEachIndexed { index, height ->
                val x = gap * (index + 1)
                drawLine(
                    brush = Brush.verticalGradient(listOf(PulsePeach, PulsePeachStrong)),
                    start = Offset(x, size.height / 2f - height / 2f),
                    end = Offset(x, size.height / 2f + height / 2f),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        Column {
            Text("Pulse", color = PulseText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(
                "Paid Audio Conversations",
                color = PulseTextSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun PeachButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PulsePeach,
            contentColor = PulseBackground,
            disabledContainerColor = PulsePeach.copy(alpha = 0.45f),
            disabledContentColor = PulseBackground.copy(alpha = 0.6f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = PulseBackground,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AuthHeader(title: String, description: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PulseLogo()
        Spacer(Modifier.height(54.dp))
        Text(
            title,
            color = PulseText,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            description,
            color = PulseTextSecondary,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

