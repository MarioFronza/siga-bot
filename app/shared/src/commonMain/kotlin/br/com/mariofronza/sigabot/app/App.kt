package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import br.com.mariofronza.sigabot.app.design.AgisNavFrame
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.LocalToast
import br.com.mariofronza.sigabot.app.design.ToastHost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Box
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.SideNavAccount
import br.com.mariofronza.sigabot.app.design.Tab
import br.com.mariofronza.sigabot.app.design.ToastState
import br.com.mariofronza.sigabot.app.design.WindowWidth

@Composable
fun App(graph: AppGraph, resetToken: String? = null, onNavHostReady: suspend (NavController) -> Unit = {}) {
    val dark = when (graph.appearance.mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    AgisTheme(dark) {
        val scope = rememberCoroutineScope()
        CompositionLocalProvider(LocalToast provides remember { ToastState(scope) }) {
            Box(Modifier.fillMaxSize()) {
                val start by produceState<Any?>(null, graph) { value = startDestination(graph.tokens, resetToken) }
                start?.let { destination ->
                    val navController = rememberNavController()
                    Navigation(graph, navController, destination)
                    LaunchedEffect(navController) { onNavHostReady(navController) }
                }
                Toasts()
            }
        }
    }
}

@Composable
private fun Navigation(graph: AppGraph, navController: NavHostController, start: Any) {
    fun enter(route: Any) = navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }
    fun select(tab: Tab) = navController.navigate(
        when (tab) {
            Tab.Grades -> Home()
            Tab.Inbox -> Notifications
            Tab.Profile -> Profile
        },
    ) {
        popUpTo<Home> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    val signIn = { enter(SignIn) }

    NavHost(navController, startDestination = start) {
        composable<SignIn> {
            SignInScreen(
                viewModel { SignInViewModel(graph.client, graph.preferences, graph.push) },
                onSignedIn = { enter(Home()) },
                onSignUp = { navController.navigate(SignUp) },
                onForgotPassword = { email -> navController.navigate(ForgotPassword(email)) },
            )
        }
        composable<ForgotPassword> { entry ->
            val email = entry.toRoute<ForgotPassword>().email
            ForgotPasswordScreen(
                viewModel { ForgotPasswordViewModel(graph.client, email) },
                onBack = { if (!navController.popBackStack()) signIn() },
                onSignIn = signIn,
            )
        }
        composable<NewPassword> { entry ->
            val token = entry.toRoute<NewPassword>().token
            NewPasswordScreen(
                viewModel { NewPasswordViewModel(graph.client, token) },
                onSignIn = signIn,
                onNewLink = { navController.navigate(ForgotPassword()) { popUpTo<NewPassword> { inclusive = true } } },
            )
        }
        composable<SignUp> {
            SignUpScreen(
                viewModel { SignUpViewModel(graph.client, graph.preferences, graph.push) },
                onSignedIn = { enter(Home()) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<Home> { entry ->
            val opening = entry.toRoute<Home>().opening
            val grades = viewModel { GradesViewModel(graph.client, opening = opening) }
            AgisNavFrame(Tab.Grades, ::select, account = { Account(grades) }) { bottomBar ->
                GradesScreen(
                    grades,
                    onSignedOut = signIn,
                    onSigaCredential = { navController.navigate(UpdateSigaCredential) },
                    onOpenSubject = { navController.navigate(it) },
                    bottomBar = bottomBar,
                )
            }
        }
        composable<SubjectDetail> { entry ->
            val home = remember(entry) { navController.getBackStackEntry<Home>() }
            val grades = viewModel(home) { GradesViewModel(graph.client) }
            val route = entry.toRoute<SubjectDetail>()
            if (LocalWindowWidth.current >= WindowWidth.Large) {
                LaunchedEffect(route) {
                    grades.focus(route)
                    navController.popBackStack<SubjectDetail>(inclusive = true)
                }
            }
            val screen = @Composable { SubjectDetailScreen(grades, route, onBack = { navController.popBackStack() }, onSignedOut = signIn) }
            if (LocalWindowWidth.current >= WindowWidth.Expanded) AgisNavFrame(Tab.Grades, ::select, account = { Account(grades) }) { screen() } else screen()
        }
        composable<Notifications> { entry ->
            AgisNavFrame(Tab.Inbox, ::select, account = { Account(graph, navController, entry) }) { bottomBar ->
                NotificationsScreen(
                    viewModel { NotificationsViewModel(graph.client) },
                    onSignedOut = signIn,
                    onOpenTerm = { term ->
                        navController.navigate(Home(term.year, term.term)) {
                            popUpTo<Home> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    bottomBar = bottomBar,
                )
            }
        }
        composable<Profile> { entry ->
            AgisNavFrame(Tab.Profile, ::select, account = { Account(graph, navController, entry) }) { bottomBar ->
                ProfileScreen(
                    viewModel { ProfileViewModel(graph.client, graph.push) },
                    theme = graph.appearance.mode,
                    onSigaCredential = { navController.navigate(UpdateSigaCredential) },
                    onAppearance = { navController.navigate(AppearanceSettings) },
                    onSignedOut = signIn,
                    bottomBar = bottomBar,
                )
            }
        }
        composable<UpdateSigaCredential> {
            SigaCredentialScreen(
                viewModel { SigaCredentialViewModel(graph.client) },
                onSaved = { navController.popBackStack() },
                onSignedOut = signIn,
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppearanceSettings> {
            AppearanceScreen(graph.appearance, onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun Account(graph: AppGraph, navController: NavController, entry: NavBackStackEntry) {
    val home = remember(entry) { runCatching { navController.getBackStackEntry<Home>() }.getOrNull() } ?: return
    val grades = viewModel(home) { GradesViewModel(graph.client, opening = home.toRoute<Home>().opening) }
    LaunchedEffect(grades) { grades.open() }
    Account(grades)
}

@Composable
private fun Account(grades: GradesViewModel) {
    val state by grades.uiState.collectAsStateWithLifecycle()
    SideNavAccount(state.firstName, if (state.refreshing) "Sincronizando…" else updated(state.lastSyncedAt))
}

@Composable
private fun BoxScope.Toasts() {
    val width = LocalWindowWidth.current
    val placement = when (width) {
        WindowWidth.Compact -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = BOTTOM_NAV_HEIGHT)
        WindowWidth.Medium -> Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
        else -> Modifier.align(Alignment.BottomEnd)
    }
    ToastHost(placement)
}

private val BOTTOM_NAV_HEIGHT = 72.dp
