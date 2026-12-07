package com.saush.pulse.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saush.pulse.data.remote.Listener
import com.saush.pulse.ui.components.PeachButton
import com.saush.pulse.ui.components.PulseLogo
import com.saush.pulse.ui.theme.PulseBackground
import com.saush.pulse.ui.theme.PulseBorder
import com.saush.pulse.ui.theme.PulseGreen
import com.saush.pulse.ui.theme.PulsePeach
import com.saush.pulse.ui.theme.PulsePeachStrong
import com.saush.pulse.ui.theme.PulseSurface
import com.saush.pulse.ui.theme.PulseText
import com.saush.pulse.ui.theme.PulseTextSecondary

private enum class MainTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Wallet("Wallet", Icons.Default.AccountBalanceWallet),
    History("History", Icons.Default.History),
    Settings("Settings", Icons.Default.Settings),
}

@Composable
fun MainScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onSelectTopUp: (Int) -> Unit,
    onTopUp: () -> Unit,
    onCall: (Listener) -> Unit,
    onEndCall: () -> Unit,
    onDismissCallSummary: () -> Unit,
    onLogout: () -> Unit,
) {
    state.activeCall?.let { call ->
        ActiveCallScreen(
            call = call,
            elapsedSeconds = state.displayedElapsedSeconds,
            ending = state.endingCall,
            error = state.error,
            onEndCall = onEndCall,
        )
        return
    }
    state.completedCall?.let { call ->
        CallSummaryScreen(call, onDismissCallSummary)
        return
    }
    var tab by remember { mutableStateOf(MainTab.Home) }
    Scaffold(
        containerColor = PulseBackground,
        bottomBar = { BottomBar(tab) { tab = it } },
    ) { padding ->
        when (tab) {
            MainTab.Home -> HomeContent(state, onRefresh, { tab = MainTab.Wallet }, onCall, Modifier.padding(padding))
            MainTab.Wallet -> WalletContent(state, onSelectTopUp, onTopUp, Modifier.padding(padding))
            MainTab.History -> EmptySection("Call history", "Completed calls will appear here.", Modifier.padding(padding))
            MainTab.Settings -> SettingsSection(onLogout, Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onWallet: () -> Unit,
    onCall: (Listener) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        PulseLogo()
        BalanceCard(state.balancePaise, onWallet)
        if (state.loading) {
            Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PulsePeach)
            }
        } else if (state.error != null) {
            Text(
                "${state.error}\nTap to retry",
                color = PulsePeach,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onRefresh),
            )
        } else {
            val listener = state.listeners.firstOrNull()
            if (listener != null) ListenerCard(listener, state.balancePaise >= 100, state.startingCall) { onCall(listener) }
            FeatureRow()
        }
    }
}

@Composable
private fun BalanceCard(balancePaise: Int, onWallet: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(PulseSurface, RoundedCornerShape(26.dp))
            .border(1.dp, PulseBorder, RoundedCornerShape(26.dp)).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Wallet, null, tint = PulsePeach, modifier = Modifier.size(34.dp))
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text("Wallet Balance", color = PulseTextSecondary)
            Text(formatRupees(balancePaise), color = PulseText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier.background(PulsePeach, RoundedCornerShape(18.dp)).clickable(onClick = onWallet).padding(14.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Add, null, tint = PulseBackground)
            Text("Top Up", color = PulseBackground, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ListenerCard(listener: Listener, canCall: Boolean, starting: Boolean, onCall: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(
            Brush.linearGradient(listOf(Color(0xFF302A27), Color(0xFF1D1D1E))),
            RoundedCornerShape(30.dp),
        ).border(1.dp, PulseBorder, RoundedCornerShape(30.dp)).padding(26.dp),
    ) {
        Text("Talk to", color = PulseTextSecondary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(listener.name, color = PulseText, fontSize = 48.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(PulseGreen, CircleShape))
            Text("  Online Now", color = PulseText, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(20.dp))
        Text("A warm and friendly listener, ready to talk whenever you need.", color = PulseTextSecondary, lineHeight = 22.sp)
        Spacer(Modifier.height(28.dp))
        PeachButton(
            text = if (canCall) "Call ${listener.name}  ·  ₹1/min" else "Add ₹1 to call",
            onClick = onCall,
            enabled = canCall,
            loading = starting,
        )
    }
}

@Composable
private fun FeatureRow() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Feature(Icons.Default.Call, "Instant Call", "Connect in seconds", Modifier.weight(1f))
        Feature(Icons.Default.Lock, "Private & Safe", "Conversations stay private", Modifier.weight(1f))
        Feature(Icons.Default.Wallet, "Pay As You Talk", "₹1 per minute", Modifier.weight(1f))
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, detail: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = PulsePeach, modifier = Modifier.size(30.dp))
        Text(title, color = PulseText, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, fontSize = 13.sp)
        Text(detail, color = PulseTextSecondary, textAlign = TextAlign.Center, fontSize = 11.sp)
    }
}

@Composable
private fun WalletContent(
    state: HomeUiState,
    onSelect: (Int) -> Unit,
    onTopUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        PulseLogo()
        Spacer(Modifier.height(40.dp))
        Text("Add to Wallet", color = PulseText, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("Top up your balance to keep conversations going.", color = PulseTextSecondary)
        Spacer(Modifier.height(28.dp))
        BalanceCard(state.balancePaise) {}
        Spacer(Modifier.height(28.dp))
        Text("Select Amount", color = PulseText, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(500, 1000, 2000).forEach { amount ->
                val selected = state.selectedTopUpPaise == amount
                Box(
                    Modifier.weight(1f).background(
                        if (selected) PulsePeach.copy(alpha = .22f) else PulseSurface,
                        RoundedCornerShape(16.dp),
                    ).border(1.dp, if (selected) PulsePeach else PulseBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelect(amount) }.padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("₹${amount / 100}", color = PulseText, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(30.dp))
        PeachButton("Add ₹${state.selectedTopUpPaise / 100}", onTopUp, loading = state.topUpLoading)
        state.message?.let { Text(it, color = PulseGreen, modifier = Modifier.padding(top = 16.dp)) }
        state.error?.let { Text(it, color = PulsePeachStrong, modifier = Modifier.padding(top = 16.dp)) }
        Text("Mock top-up only — no real payment will be processed.", color = PulseTextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top = 20.dp))
    }
}

@Composable
private fun EmptySection(title: String, detail: String, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = PulseText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = PulseTextSecondary)
        }
    }
}

@Composable
private fun SettingsSection(onLogout: () -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PulseLogo()
        Spacer(Modifier.weight(1f))
        PeachButton("Log out", onLogout)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF171819)).navigationBarsPadding().padding(8.dp, 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        MainTab.entries.forEach { tab ->
            Column(
                Modifier.weight(1f).clickable { onSelect(tab) }.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, tab.label, tint = if (selected == tab) PulsePeach else PulseTextSecondary)
                Text(tab.label, color = if (selected == tab) PulsePeach else PulseTextSecondary, fontSize = 11.sp)
            }
        }
    }
}

private fun formatRupees(paise: Int) = "₹${"%.2f".format(paise / 100.0)}"
