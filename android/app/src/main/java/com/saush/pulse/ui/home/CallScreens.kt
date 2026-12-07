package com.saush.pulse.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saush.pulse.data.remote.CallResponse
import com.saush.pulse.ui.components.PeachButton
import com.saush.pulse.ui.theme.PulseBackground
import com.saush.pulse.ui.theme.PulseBorder
import com.saush.pulse.ui.theme.PulseEndCall
import com.saush.pulse.ui.theme.PulseGreen
import com.saush.pulse.ui.theme.PulsePeach
import com.saush.pulse.ui.theme.PulseSurface
import com.saush.pulse.ui.theme.PulseSurfaceElevated
import com.saush.pulse.ui.theme.PulseText
import com.saush.pulse.ui.theme.PulseTextSecondary

@Composable
fun ActiveCallScreen(
    call: CallResponse,
    elapsedSeconds: Int,
    ending: Boolean,
    error: String?,
    onEndCall: () -> Unit,
) {
    BackHandler(enabled = !ending, onBack = onEndCall)
    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(PulseSurfaceElevated, PulseBackground)),
        ).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Box(
            Modifier.size(150.dp).background(PulsePeach.copy(alpha = .14f), CircleShape)
                .border(1.dp, PulsePeach.copy(alpha = .55f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(call.listener.name.take(1), color = PulsePeach, fontSize = 64.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(28.dp))
        Text(call.listener.name, color = PulseText, fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Text("Connected", color = PulseGreen, fontSize = 17.sp)
        Spacer(Modifier.height(14.dp))
        Text(formatDuration(elapsedSeconds), color = PulseText, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.background(PulseSurface, RoundedCornerShape(20.dp)).border(1.dp, PulseBorder, RoundedCornerShape(20.dp)).padding(18.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Wallet, null, tint = PulsePeach)
            Text("  ${formatCallRupees(call.balancePaise)} remaining", color = PulseText)
        }
        Text("₹${call.ratePerMinutePaise / 100}/min · billed per started minute", color = PulseTextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.weight(1f))
        error?.let { Text(it, color = PulsePeach, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 14.dp)) }
        Button(
            onClick = onEndCall,
            enabled = !ending,
            colors = ButtonDefaults.buttonColors(containerColor = PulseEndCall),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().height(58.dp),
        ) {
            Icon(Icons.Default.CallEnd, null)
            Text(if (ending) " Ending…" else " End call", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun CallSummaryScreen(call: CallResponse, onBackHome: () -> Unit) {
    BackHandler(onBack = onBackHome)
    Column(
        Modifier.fillMaxSize().background(PulseBackground).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(64.dp))
        Box(Modifier.size(76.dp).background(PulseGreen.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Check, null, tint = PulseGreen, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Call Ended", color = PulseText, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(26.dp))
        Column(
            Modifier.fillMaxWidth().background(PulseSurface, RoundedCornerShape(26.dp))
                .border(1.dp, PulseBorder, RoundedCornerShape(26.dp)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp),
        ) {
            Text(call.listener.name, color = PulseText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            SummaryRow("Duration", formatDuration(call.elapsedSeconds))
            SummaryRow("Amount charged", formatCallRupees(call.billedMinutes * call.ratePerMinutePaise))
            SummaryRow("Remaining balance", formatCallRupees(call.balancePaise))
            SummaryRow("Reason", reasonLabel(call.endReason))
        }
        Spacer(Modifier.weight(1f))
        PeachButton("Back to home", onBackHome)
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PulseTextSecondary)
        Text(value, color = PulseText, fontWeight = FontWeight.SemiBold)
    }
}

private fun reasonLabel(reason: String?) = when (reason) {
    "USER_ENDED" -> "You ended the call"
    "INSUFFICIENT_BALANCE" -> "Balance ran out"
    else -> "Call ended"
}

private fun formatDuration(totalSeconds: Int): String =
    "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)

private fun formatCallRupees(paise: Int) = "₹${"%.2f".format(paise / 100.0)}"
