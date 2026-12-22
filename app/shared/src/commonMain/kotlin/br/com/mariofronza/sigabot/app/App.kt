package br.com.mariofronza.sigabot.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.LocalToast
import br.com.mariofronza.sigabot.app.design.ToastState

@Composable
fun App(graph: AppGraph) {
    AgisTheme {
        CompositionLocalProvider(LocalToast provides remember { ToastState() }) {
            val start by produceState<Any?>(null, graph) { value = startDestination(graph.tokens) }
            start?.let { destination -> Navigation(graph, rememberNavController(), destination) }
        }
    }
}

@Composable
private fun Navigation(graph: AppGraph, navController: NavHostController, start: Any) {
    fun enter(route: Any) = navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }

    NavHost(navController, startDestination = start) {
        composable<SignIn> {
            SignInScreen(
                viewModel { SignInViewModel(graph.client, graph.preferences, graph.push) },
                onSignedIn = { enter(Home) },
                onSignUp = { navController.navigate(SignUp) },
            )
        }
        composable<SignUp> {
            SignUpScreen(
                viewModel { SignUpViewModel(graph.client, graph.preferences, graph.push) },
                onSignedIn = { enter(Home) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<Home> {
            GradesScreen(
                viewModel { GradesViewModel(graph.client, push = graph.push) },
                onSignedOut = { enter(SignIn) },
                onNotifications = { navController.navigate(Notifications) },
                onSigaCredential = { navController.navigate(UpdateSigaCredential) },
            )
        }
        composable<UpdateSigaCredential> {
            SigaCredentialScreen(
                viewModel { SigaCredentialViewModel(graph.client) },
                onSaved = { navController.popBackStack() },
                onSignedOut = { enter(SignIn) },
                onBack = { navController.popBackStack() },
            )
        }
        notifications(graph, navController, onSignedOut = { enter(SignIn) })
    }
}
