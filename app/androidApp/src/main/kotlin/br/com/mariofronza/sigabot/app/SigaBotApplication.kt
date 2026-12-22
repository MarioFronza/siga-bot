package br.com.mariofronza.sigabot.app

import android.app.Application
import com.onesignal.OneSignal

class SigaBotApplication : Application() {
    val graph by lazy { AppGraph(AndroidTokenStore(this), AndroidPreferences(this), push = OneSignalPush) }

    override fun onCreate() {
        super.onCreate()
        OneSignal.initWithContext(this, BuildConfig.ONESIGNAL_APP_ID)
    }
}
