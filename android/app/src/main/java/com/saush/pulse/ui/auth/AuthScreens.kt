package com.saush.pulse.ui.auth

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saush.pulse.ui.components.AuthHeader
import com.saush.pulse.ui.components.GlassPanel
import com.saush.pulse.ui.components.PeachButton
import com.saush.pulse.ui.components.PulseBackground
import com.saush.pulse.ui.components.PulseLogo
import com.saush.pulse.ui.theme.PulseBorder
import com.saush.pulse.ui.theme.PulsePeach
import com.saush.pulse.ui.theme.PulseSurfaceElevated
import com.saush.pulse.ui.theme.PulseText
import com.saush.pulse.ui.theme.PulseTextSecondary

@Composable
fun PhoneLoginScreen(
    state: AuthUiState,
    onPhoneChanged: (String) -> Unit,
    onContinue: () -> Unit,
) {
    PulseBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            AuthHeader(
                title = "Welcome to Pulse",
                description = "Talk to real people through paid audio conversations",
            )
            Spacer(Modifier.height(34.dp))
            OutlinedTextField(
                value = state.phoneDigits,
                onValueChange = onPhoneChanged,
                modifier = Modifier.fillMaxWidth(),
                prefix = { Text("🇮🇳  +91  ", color = PulseText, fontWeight = FontWeight.SemiBold) },
                singleLine = true,
                textStyle = TextStyle(color = PulseText, fontSize = 18.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PulseSurfaceElevated.copy(alpha = 0.78f),
                    unfocusedContainerColor = PulseSurfaceElevated.copy(alpha = 0.65f),
                    focusedBorderColor = PulsePeach,
                    unfocusedBorderColor = PulseBorder,
                    cursorColor = PulsePeach,
                ),
            )
            ErrorMessage(state.error)
            Spacer(Modifier.height(24.dp))
            PeachButton("Continue  →", onContinue, loading = state.loading)
            Spacer(Modifier.weight(1f))
            Text(
                "By continuing, you agree to the assessment demo terms of use.",
                color = PulseTextSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun OtpVerificationScreen(
    state: AuthUiState,
    onOtpChanged: (String) -> Unit,
    onVerify: () -> Unit,
    onBack: () -> Unit,
) {
    PulseBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = PulseText)
                }
                Spacer(Modifier.weight(1f))
            }
            PulseLogo()
            Spacer(Modifier.height(44.dp))
            Text(
                "Verify your number",
                color = PulseText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "We've sent a 6-digit OTP to\n+91 ${state.phoneDigits}",
                color = PulseTextSecondary,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(32.dp))
            OtpInput(state.otp, onOtpChanged)
            state.developmentOtp?.let { code ->
                Spacer(Modifier.height(22.dp))
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Development OTP: $code",
                        modifier = Modifier.fillMaxWidth(),
                        color = PulseTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            ErrorMessage(state.error)
            Spacer(Modifier.height(28.dp))
            PeachButton(
                text = "Verify  →",
                onClick = onVerify,
                enabled = state.otp.length == 6,
                loading = state.loading,
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Request a new code by returning to the phone screen.",
                color = PulseTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OtpInput(value: String, onValueChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(PulsePeach),
        textStyle = TextStyle(color = PulseText),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                repeat(6) { index ->
                    Box(
                        modifier = Modifier
                            .size(48.dp, 56.dp)
                            .background(PulseSurfaceElevated.copy(alpha = 0.78f), MaterialTheme.shapes.medium),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            value.getOrNull(index)?.toString().orEmpty(),
                            color = PulseText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun AuthenticatedPlaceholder(onLogout: () -> Unit) {
    PulseBackground {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PulseLogo()
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onLogout) {
                    Icon(Icons.Rounded.Logout, "Log out", tint = PulseText)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "Authentication complete",
                modifier = Modifier.fillMaxWidth(),
                color = PulseText,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Home, wallet, and calling arrive in Phase 7.",
                modifier = Modifier.fillMaxWidth(),
                color = PulseTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun InitializingScreen() {
    PulseBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = PulsePeach)
        }
    }
}

@Composable
private fun ErrorMessage(message: String?) {
    if (message != null) {
        Spacer(Modifier.height(12.dp))
        Text(
            message,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

