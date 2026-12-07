package com.saush.pulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.saush.pulse.ui.auth.AuthViewModel
import com.saush.pulse.ui.auth.InitializingScreen
import com.saush.pulse.ui.auth.OtpVerificationScreen
import com.saush.pulse.ui.auth.PhoneLoginScreen
import com.saush.pulse.data.repository.HomeRepository
import com.saush.pulse.ui.home.HomeViewModel
import com.saush.pulse.ui.home.MainScreen
import com.saush.pulse.ui.theme.PulseTheme

private object Routes {
    const val LOGIN = "login"
    const val OTP = "otp"
    const val HOME = "home"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PulseApplication).container

        setContent {
            PulseTheme {
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.Factory(container.authRepository),
                )
                PulseApp(authViewModel, container.homeRepository)
            }
        }
    }
}

@Composable
private fun PulseApp(viewModel: AuthViewModel, homeRepository: HomeRepository) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.initializing) {
        InitializingScreen()
        return
    }

    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    LaunchedEffect(state.otpRequested) {
        if (state.otpRequested && currentRoute == Routes.LOGIN) {
            navController.navigate(Routes.OTP)
        }
    }

    LaunchedEffect(state.authenticated) {
        if (state.authenticated && currentRoute != null && currentRoute != Routes.HOME) {
            navController.navigate(Routes.HOME) {
                popUpTo(Routes.LOGIN) { inclusive = true }
            }
        } else if (!state.authenticated && currentRoute == Routes.HOME) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(Routes.HOME) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (state.authenticated) Routes.HOME else Routes.LOGIN,
    ) {
        composable(Routes.LOGIN) {
            PhoneLoginScreen(
                state = state,
                onPhoneChanged = viewModel::updatePhone,
                onContinue = viewModel::requestOtp,
            )
        }
        composable(Routes.OTP) {
            OtpVerificationScreen(
                state = state,
                onOtpChanged = viewModel::updateOtp,
                onVerify = viewModel::verifyOtp,
                onBack = {
                    viewModel.returnToPhone()
                    navController.popBackStack()
                },
            )
        }
        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(homeRepository),
            )
            val homeState by homeViewModel.state.collectAsStateWithLifecycle()
            MainScreen(
                state = homeState,
                onRefresh = homeViewModel::refresh,
                onSelectTopUp = homeViewModel::selectTopUp,
                onTopUp = homeViewModel::topUp,
                onCall = homeViewModel::startCall,
                onEndCall = homeViewModel::endCall,
                onDismissCallSummary = homeViewModel::dismissCallSummary,
                onLogout = viewModel::logout,
            )
        }
    }
}

