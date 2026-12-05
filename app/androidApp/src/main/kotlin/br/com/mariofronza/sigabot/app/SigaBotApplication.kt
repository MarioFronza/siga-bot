package br.com.mariofronza.sigabot.app

import android.app.Application

class SigaBotApplication : Application() {
    val graph by lazy { AppGraph(AndroidTokenStore(this)) }
}
