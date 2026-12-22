package br.com.mariofronza.sigabot.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

private val graph by lazy { AppGraph(KeychainTokenStore(), UserDefaultsPreferences()) }

fun MainViewController(): UIViewController = ComposeUIViewController { App(graph) }
